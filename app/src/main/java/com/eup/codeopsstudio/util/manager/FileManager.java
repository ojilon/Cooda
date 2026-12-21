/*
 * This file is part of CodeOps Studio.
 * CodeOps Studio - Code anywhere anytime
 * https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see https://www.gnu.org/licenses/
 *
 * If you have more questions, feel free to message Etido Peter if you have any
 * questions or need additional information. Email: euptron@gmail.com
 */

package com.eup.codeopsstudio.util.manager;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.AsyncTask;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;

import com.eup.codeopsstudio.R;
import com.github.ojilon.cooda.common.models.MetaDocument;
import com.github.ojilon.cooda.common.util.FileUtil;
import com.eup.codeopsstudio.databinding.LayoutDialogProgressBinding;
import com.eup.codeopsstudio.databinding.LayoutDialogTextInputBinding;
import com.eup.codeopsstudio.domain.FileAction;
import com.eup.codeopsstudio.logger.Logger;
import com.eup.codeopsstudio.util.BinaryFileChecker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;

/**
 * A class for managing files globally.
 *
 * <p>All file transactions are carried out using this class.
 *
 * @since 28-7-2023
 */
public class FileManager {

    public static final String LOG_TAG = "FileManager";
    public static final Comparator<File> DIR_FIRST_SORT = (a, b) -> {
        if (a.isDirectory() && b.isFile()) return -1;
        if (a.isFile() && b.isDirectory()) return 1;
        return String.CASE_INSENSITIVE_ORDER.compare(a.getName(), b.getName());
    };
    private final Context context;
    private final Logger logger;
    private AlertDialog alertDialog;

    public FileManager(Context context, FragmentActivity activity) {
        this.context = context;
        logger       = new Logger(Logger.LogClass.IDE);
        logger.attach(activity);
    }

    public static boolean isOpenableFile(File file) {
        return isOpenableFile(file.getName());
    }

    public static boolean isOpenableFile(String documentName) {
        return !documentName.matches(".*\\.(wav|pdf|amr|bin|ttf|png|jpe?g|bmp|mp4|mp3|m4a|iso|so"
            + "|zip|jar|dex|odex|vdex|7z|apk|apks|xapk)$");
    }

    /**
     * True when the file name does not use one of the known binary extensions.
     *
     * <p><b>Fix:</b> the old implementation built a regex alternation from
     * {@code BINARY_FILE_FORMATS} with {@code for (int i = 0; i <= len; i++)}
     * and indexed {@code formats[i]} in both branches, throwing
     * {@link ArrayIndexOutOfBoundsException} for every call (it had no callers).
     * The logic now lives in {@link com.github.ojilon.cooda.logic.text.FileNames#isValidTextFile}.
     */
    public static boolean isValidTextFile(String documentName) {
        return com.github.ojilon.cooda.logic.text.FileNames.isValidTextFile(documentName);
    }

    /**
     * Document-aware variant of {@link #startFileTask(FileAction, File, TaskListener)}. Works for
     * both File-backed and SAF DocumentFile-backed documents.
     */
    public void startFileTask(final FileAction fileAction, final MetaDocument document,
        final TaskListener listener) {
        if (document == null) return;
        String title = "";
        String message = "";
        String hint = "";
        String fileName = "";
        String positiveButtonLabel = "";
        String negativeButtonLabel = "";

        if (fileAction == FileAction.CREATE_FILE) {
            title               = context.getString(R.string.new_file);
            message             = context.getString(R.string.prompt_contains_slashes) + "\n\n"
                + context.getString(R.string.destination_path, document.getDisplayPath());
            hint                = context.getString(R.string.prompt_file_name);
            positiveButtonLabel = context.getString(R.string.create);
            negativeButtonLabel = context.getString(R.string.cancel);
        } else if (fileAction == FileAction.CREATE_FOLDER) {
            title               = context.getString(R.string.new_folder);
            message             = context.getString(R.string.prompt_contains_slashes);
            hint                = context.getString(R.string.prompt_folder_name);
            positiveButtonLabel = context.getString(R.string.create);
            negativeButtonLabel = context.getString(R.string.cancel);
        } else {
            final String fileInfo =
                document.getName() + "[" + document.getDisplayPath() + "]";
            if (fileAction == FileAction.DELETE_FILE) {
                title               = context.getString(R.string.confirm_delete);
                message             = context.getString(R.string.msg_confirm_delete, fileInfo);
                positiveButtonLabel = context.getString(R.string.yes);
                negativeButtonLabel = context.getString(R.string.no);
            } else if (fileAction == FileAction.DELETE_FOLDER) {
                title               = context.getString(R.string.confirm_delete);
                message             = context.getString(R.string.msg_confirm_delete, fileInfo);
                positiveButtonLabel = context.getString(R.string.yes);
                negativeButtonLabel = context.getString(R.string.no);
            } else if (fileAction == FileAction.RENAME_FILE) {
                fileName            = document.getName();
                title               = context.getString(R.string.rename);
                message             = context.getString(R.string.msg_rename,
                    context.getString(R.string.file));
                hint                = context.getString(R.string.prompt_new_name);
                positiveButtonLabel = context.getString(R.string.rename);
                negativeButtonLabel = context.getString(R.string.cancel);
            } else if (fileAction == FileAction.RENAME_FOLDER) {
                fileName            = document.getName();
                title               = context.getString(R.string.rename);
                message             = context.getString(R.string.msg_rename,
                    context.getString(R.string.folder));
                hint                = context.getString(R.string.prompt_new_name);
                positiveButtonLabel = context.getString(R.string.yes);
                negativeButtonLabel = context.getString(R.string.cancel);
            }
        }
        LayoutDialogTextInputBinding binding =
            LayoutDialogTextInputBinding.inflate(LayoutInflater.from(context));
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setTitle(title);
        builder.setMessage(message);
        if (fileAction == FileAction.CREATE_FILE || fileAction == FileAction.CREATE_FOLDER
            || fileAction == FileAction.RENAME_FILE || fileAction == FileAction.RENAME_FOLDER) {
            builder.setView(binding.getRoot());
            binding.tilName.setHint(hint);
            if (binding.tilName.getEditText() != null) {
                binding.tilName.getEditText().setText(fileName);
            }
        }

        builder.setPositiveButton(positiveButtonLabel, (dialog, which) -> {
            if (binding.tilName.getEditText() != null) {
                executeDocumentFileTask(fileAction,
                    binding.tilName.getEditText().getText().toString(), document, listener);
            }
        });
        builder.setNegativeButton(negativeButtonLabel, null);
        builder.show();
    }

    @SuppressLint("StaticFieldLeak")
    @SuppressWarnings("deprecation")
    private void executeDocumentFileTask(final FileAction fileAction, final String newFileName,
        final MetaDocument document, final TaskListener listener) {
        new AsyncTask<Void, Integer, Object>() {
            @Override
            protected Object doInBackground(Void... params) {
                switch (fileAction) {
                    case CREATE_FILE:
                        return createDocumentFile(document, newFileName);
                    case CREATE_FOLDER:
                        return createDocumentFolder(document, newFileName);
                    case DELETE_FILE:
                    case DELETE_FOLDER:
                        return document.delete();
                    case RENAME_FILE:
                    case RENAME_FOLDER:
                        return renameDocument(document, newFileName);
                    default:
                        return null;
                }
            }

            @Override
            protected void onPreExecute() {
                if (fileAction == FileAction.DELETE_FILE
                    || fileAction == FileAction.DELETE_FOLDER) {
                    showProgressDialog(fileAction, document);
                }
            }

            @Override
            protected void onPostExecute(Object result) {
                if (fileAction == FileAction.DELETE_FILE
                    || fileAction == FileAction.DELETE_FOLDER) {
                    hideProgressDialog();
                }
                if (result instanceof Boolean || result instanceof MetaDocument) {
                    listener.onTaskComplete(result);
                }
            }
        }.execute();
    }

    private void showProgressDialog(FileAction fileAction, MetaDocument document) {
        LayoutDialogProgressBinding binding =
            LayoutDialogProgressBinding.inflate(LayoutInflater.from(context));
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setView(binding.getRoot());
        final String SPACE = " ";
        if (fileAction == FileAction.DELETE_FILE || fileAction == FileAction.DELETE_FOLDER) {
            binding.textView.setText(
                context.getString(R.string.msg_deleting_action, SPACE + document.getName()));
        } else {
            binding.textView.setText(context.getString(R.string.processing)
                + context.getString(com.eup.codeopsstudio.R.string.three_ellipsis));
        }
        builder.setCancelable(false);
        alertDialog = builder.show();
    }

    @Nullable
    private MetaDocument createDocumentFile(MetaDocument currentDir, String fileName) {
        try {
            MetaDocument existing = currentDir.resolve(fileName);
            if (existing != null && existing.exists()) return existing;
            MetaDocument created = currentDir.createFile(fileName, "text/plain");
            if (created == null) {
                logger.e(LOG_TAG, context.getString(R.string.failed_to_create_file) + " ["
                    + currentDir.getDisplayPath() + "]");
            }
            return created;
        } catch (Exception e) {
            logger.e(LOG_TAG, context.getString(R.string.failed_to_create_file) + " ["
                + context.getString(R.string.cause) + "] " + e.getMessage());
            return null;
        }
    }

    @Nullable
    private MetaDocument createDocumentFolder(MetaDocument currentDir, String folderName) {
        try {
            MetaDocument existing = currentDir.resolve(folderName);
            if (existing != null && existing.exists() && existing.isDirectory()) return existing;
            MetaDocument created = currentDir.createDirectoryDocument(folderName);
            if (created == null) {
                logger.e(LOG_TAG, context.getString(R.string.failed_to_create_folder) + " ["
                    + currentDir.getDisplayPath() + "]");
            }
            return created;
        } catch (Exception e) {
            logger.e(LOG_TAG, context.getString(R.string.failed_to_create_folder) + " ["
                + context.getString(R.string.cause) + "] " + e.getMessage());
            return null;
        }
    }

    @Nullable
    private MetaDocument renameDocument(MetaDocument document, String newName) {
        if (document.renameTo(newName)) {
            return document;
        }
        logger.e(LOG_TAG, context.getString(R.string.failed_to_rename_file) + " ["
            + document.getDisplayPath() + "]");
        return null;
    }

    public void startFileTask(final FileAction fileAction, final File file,
        final TaskListener listener) {
        String title = "";
        String message = "";
        String hint = "";
        String fileName = "";
        String positiveButtonLabel = "";
        String negativeButtonLabel = "";

        if (fileAction == FileAction.CREATE_FILE) {
            title               = context.getString(R.string.new_file);
            message             = context.getString(R.string.prompt_contains_slashes) + "\n\n"
                + context.getString(R.string.destination_path, file.getAbsolutePath());
            hint                = context.getString(R.string.prompt_file_name);
            positiveButtonLabel = context.getString(R.string.create);
            negativeButtonLabel = context.getString(R.string.cancel);
        } else if (fileAction == FileAction.CREATE_FOLDER) {
            title               = context.getString(R.string.new_folder);
            message             = context.getString(R.string.prompt_contains_slashes);
            hint                = context.getString(R.string.prompt_folder_name);
            positiveButtonLabel = context.getString(R.string.create);
            negativeButtonLabel = context.getString(R.string.cancel);
        } else {
            final String fileInfo = file.getName() + "[" + file.getAbsolutePath() + "]";
            if (fileAction == FileAction.DELETE_FILE) {
                title               = context.getString(R.string.confirm_delete);
                message             = context.getString(R.string.msg_confirm_delete, fileInfo);
                positiveButtonLabel = context.getString(R.string.yes);
                negativeButtonLabel = context.getString(R.string.no);
            } else if (fileAction == FileAction.DELETE_FOLDER) {
                title               = context.getString(R.string.confirm_delete);
                message             = context.getString(R.string.msg_confirm_delete, fileInfo);
                positiveButtonLabel = context.getString(R.string.yes);
                negativeButtonLabel = context.getString(R.string.no);
            } else if (fileAction == FileAction.RENAME_FILE) {
                fileName            = file.getName();
                title               = context.getString(R.string.rename);
                message             = context.getString(R.string.msg_rename,
                    context.getString(R.string.file));
                hint                = context.getString(R.string.prompt_new_name);
                positiveButtonLabel = context.getString(R.string.rename);
                negativeButtonLabel = context.getString(R.string.cancel);
            } else if (fileAction == FileAction.RENAME_FOLDER) {
                fileName            = file.getName();
                title               = context.getString(R.string.rename);
                message             = context.getString(R.string.msg_rename,
                    context.getString(R.string.folder));
                hint                = context.getString(R.string.prompt_new_name);
                positiveButtonLabel = context.getString(R.string.yes);
                negativeButtonLabel = context.getString(R.string.cancel);
            }
        }
        LayoutDialogTextInputBinding binding =
            LayoutDialogTextInputBinding.inflate(LayoutInflater.from(context));
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setTitle(title);
        builder.setMessage(message);
        if (fileAction == FileAction.CREATE_FILE || fileAction == FileAction.CREATE_FOLDER
            || fileAction == FileAction.RENAME_FILE || fileAction == FileAction.RENAME_FOLDER) {
            builder.setView(binding.getRoot());
            binding.tilName.setHint(hint);
            if (binding.tilName.getEditText() != null) {
                binding.tilName.getEditText().setText(fileName);
            }
        }

        builder.setPositiveButton(positiveButtonLabel, (dialog, which) -> {
            if (binding.tilName.getEditText() != null) {
                executeFileTask(fileAction, binding.tilName.getEditText().getText()
                                                           .toString(), file, listener);
            }
        });

        builder.setNegativeButton(negativeButtonLabel, null);
        builder.show();
    }

    @SuppressLint("StaticFieldLeak")
    @SuppressWarnings("deprecation")
    private void executeFileTask(final FileAction fileAction, final String newFileName,
        final File file, final TaskListener listener) {
        new AsyncTask<Void, Integer, Object>() {

            @Override
            protected Object doInBackground(Void... params) {
                if (fileAction == FileAction.CREATE_FILE) {
                    return createFile(file, newFileName);
                } else if (fileAction == FileAction.CREATE_FOLDER) {
                    return createFolder(file, newFileName);
                } else if (fileAction == FileAction.DELETE_FILE) {
                    return deleteFile(file);
                } else if (fileAction == FileAction.DELETE_FOLDER) {
                    return deleteFolder(file);
                } else if (fileAction == FileAction.RENAME_FILE) {
                    return renameFile(file, newFileName);
                } else if (fileAction == FileAction.RENAME_FOLDER) {
                    return renameFolder(file, newFileName);
                }
                return null;
            }

            @Override
            protected void onPreExecute() {
                if (fileAction == FileAction.DELETE_FILE) {
                    showProgressDialog(fileAction, file);
                } else if (fileAction == FileAction.DELETE_FOLDER) {
                    showProgressDialog(fileAction, file);
                }
            }

            @Override
            protected void onPostExecute(Object result) {
                if (fileAction == FileAction.DELETE_FILE) {
                    hideProgressDialog();
                } else if (fileAction == FileAction.DELETE_FOLDER) {
                    hideProgressDialog();
                }
                if (result instanceof Boolean) {
                    listener.onTaskComplete(result);
                } else if (result instanceof File) {
                    listener.onTaskComplete(result);
                }
            }
        }.execute();
    }

    private void showProgressDialog(FileAction fileAction, File file) {
        LayoutDialogProgressBinding binding =
            LayoutDialogProgressBinding.inflate(LayoutInflater.from(context));

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setView(binding.getRoot());
        binding.textView.setText(getProgressDialogTitle(fileAction, file));
        builder.setCancelable(false);
        alertDialog = builder.show();
    }

    @NonNull
    private String getProgressDialogTitle(FileAction fileAction, File file) {
        String SPACE = " ";
        if (fileAction == FileAction.DELETE_FILE) {
            return context.getString(R.string.msg_deleting_action, SPACE + file.getName());
        } else if (fileAction == FileAction.DELETE_FOLDER) {
            return context.getString(R.string.msg_deleting_action, SPACE + file.getName());
        }
        return context.getString(R.string.processing)
            + context.getString(com.eup.codeopsstudio.R.string.three_ellipsis);
    }

    private void hideProgressDialog() {
        if (alertDialog != null && alertDialog.isShowing()) {
            alertDialog.dismiss();
        }
    }

    private boolean deleteFile(File file) {
        if (!file.isFile()) return false;
        return FileUtils.deleteQuietly(file);
    }

    private boolean deleteFolder(File file) {
        try {
            if (!file.isDirectory()) return false;
            FileUtils.deleteDirectory(file);
            return true;
        } catch (IOException e) {
            logger.e(LOG_TAG, context.getString(R.string.failed_to_delete_folder) + " ["
                + context.getString(R.string.cause) + "] " + e.getMessage());
            return false;
        }
    }

    private File renameFile(File file, String newName) {
        if (FileUtil.rename(file, newName)) {
            return new File(file.getParent() + File.separator + newName);
        } else {
            logger.e(LOG_TAG,
                context.getString(R.string.failed_to_rename_file) + " [" + file.getAbsolutePath()
                    + "] ");
            return null;
        }
    }

    private File renameFolder(File folder, String newFolderName) {
        if (FileUtil.rename(folder, newFolderName)) {
            return new File(folder.getParent() + File.separator + newFolderName);
        } else {
            logger.e(LOG_TAG, context.getString(R.string.failed_to_rename_folder) + " ["
                + folder.getAbsolutePath() + "] ");
            return null;
        }
    }

    @Nullable
    private File createFile(File currentDir, String fileName) {
        File newFile = new File(currentDir, fileName);
        try {
            if (!newFile.exists()) newFile.createNewFile();
            return newFile;
        } catch (IOException e) {
            logger.e(LOG_TAG, context.getString(R.string.failed_to_create_file) + " ["
                + context.getString(R.string.cause) + "] " + e.getMessage());
            return null;
        }
    }

    private File createFolder(File currentDir, String folderName) {
        File newFolder = new File(currentDir, folderName);
        try {
            if (!newFolder.exists()) newFolder.mkdir();
            return newFolder;
        } catch (Exception e) {
            logger.e(LOG_TAG, context.getString(R.string.failed_to_create_folder) + " ["
                + context.getString(R.string.cause) + "] " + e.getMessage());
            return null;
        }
    }

    public interface TaskListener {
        void onTaskComplete(Object object);
    }
}

