/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Prefix index used by the command palette. The old
 * {@code palette.ast.CommandTrie} was an empty TODO stub; {@code FileProvider}
 * scanned every item linearly on each keystroke. This is a small, tested
 * prefix tree with O(length) lookup.
 *
 * <p>Generic over the payload type; no Android imports.
 */
package com.github.ojilon.cooda.logic.text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CommandIndex<T> {

    private final Node<T> root = new Node<>(null);
    private int size;

    /** Inserts {@code key} with payload {@code value}; duplicate keys append to the payload list. */
    public void put(String key, T value) {
        if (key == null || key.isEmpty()) {
            return;
        }
        Node<T> node = root;
        for (int i = 0; i < key.length(); i++) {
            char c = Character.toLowerCase(key.charAt(i));
            node = node.children.computeIfAbsent(c, ch -> new Node<>(ch));
        }
        node.items.add(value);
        size++;
    }

    /** Exact lookup; returns an empty list when the key is absent. */
    public List<T> get(String key) {
        Node<T> node = find(key);
        return node == null ? List.of() : List.copyOf(node.items);
    }

    /** All payloads whose key starts with {@code prefix} (prefix match, then subtree). */
    public List<T> startsWith(String prefix) {
        List<T> out = new ArrayList<>();
        Node<T> node = find(prefix);
        if (node != null) {
            collect(node, out);
        }
        return out;
    }

    /** Case-insensitive substring search over stored keys (fallback for fuzzy palette queries). */
    public List<T> contains(String needle) {
        List<T> out = new ArrayList<>();
        if (needle == null || needle.isEmpty()) {
            collect(root, out);
            return out;
        }
        String lower = needle.toLowerCase();
        containsWalk(root, new StringBuilder(), lower, out);
        return out;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    private Node<T> find(String key) {
        if (key == null || key.isEmpty()) {
            return root;
        }
        Node<T> node = root;
        for (int i = 0; i < key.length(); i++) {
            node = node.children.get(Character.toLowerCase(key.charAt(i)));
            if (node == null) {
                return null;
            }
        }
        return node;
    }

    private void collect(Node<T> node, List<T> out) {
        out.addAll(node.items);
        for (Node<T> child : node.children.values()) {
            collect(child, out);
        }
    }

    private void containsWalk(Node<T> node, StringBuilder path, String needle, List<T> out) {
        if (!node.items.isEmpty() && node.key != null) {
            String candidate = path.toString().toLowerCase();
            if (candidate.contains(needle)) {
                out.addAll(node.items);
            }
        }
        for (Map.Entry<Character, Node<T>> e : node.children.entrySet()) {
            path.append(e.getKey());
            containsWalk(e.getValue(), path, needle, out);
            path.deleteCharAt(path.length() - 1);
        }
    }

    private static final class Node<T> {
        final Character key;
        final Map<Character, Node<T>> children = new HashMap<>();
        final List<T> items = new ArrayList<>();

        Node(Character key) {
            this.key = key;
        }
    }
}
