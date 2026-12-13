/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Represents a node in a trie (prefix tree) data structure.
 *
 * <p>Design note: this class holds mutable state ({@code children}, {@code data},
 * {@code nestedChildrenCount}) and therefore remains a class rather than a record.
 * It is a pure data structure with no Android framework dependencies, making it
 * a candidate for eventual reimplementation in Odin under {@code native/odin/}.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.models}
 * to {@code com.github.ojilon.cooda.common.models}.
 */

package com.github.ojilon.cooda.common.models;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a node in a trie (prefix tree) data structure. Each node can have multiple children,
 * and it holds a reference to its parent node. The node can store data of a generic type {@code T}.
 *
 * <p>Usage example:
 *
 * <pre>{@code
 * TrieNode<String> rootNode = new TrieNode<>("", null);
 * TrieNode<String> childNode = rootNode.findOrAddChild("example");
 * childNode.setData("data1");
 *
 * System.out.println("Child Node Key: " + childNode.getKey()); // example
 * System.out.println("Child Node Data: " + childNode.getData()); // data1
 * System.out.println("Nested Children Count: " + rootNode.getNestedChildrenCount()); // 1
 * }</pre>
 *
 * @param <T> The type of data stored in the trie nodes.
 * @autor Etido Peter
 */
public final class TrieNode<T> {

    private final String key;
    private final TrieNode<T> parent;
    private final Map<String, TrieNode<T>> children = new HashMap<>();
    private T data;
    private int nestedChildrenCount;

    /**
     * Constructs a TrieNode with the specified key and parent node.
     *
     * @param key    The key associated with this node.
     * @param parent The parent node of this node, or null if this is the root node.
     */
    public TrieNode(String key, TrieNode<T> parent) {
        this.key = key;
        this.parent = parent;
        this.nestedChildrenCount = 0;
    }

    /**
     * Finds a node in the trie with the specified data.
     *
     * @param key The data to find.
     * @return The node containing the specified data, or null if not found.
     */
    public TrieNode<T> findNode(T key) {
        if (data != null && data.equals(key)) return this;
        for (TrieNode<T> child : children.values()) {
            TrieNode<T> found = child.findNode(key);
            if (found != null) return found;
        }
        return null;
    }

    /**
     * Finds or adds a child node with the specified key.
     *
     * @param word The key of the child node to find or add.
     * @return The found or newly added child node.
     */
    public TrieNode<T> findOrAddChild(String word) {
        return children.computeIfAbsent(word, k -> {
            TrieNode<T> node = new TrieNode<>(k, this);
            incrementNestedChildrenCount();
            return node;
        });
    }

    /**
     * Increments the nested children count for this node and all its ancestors.
     */
    private void incrementNestedChildrenCount() {
        TrieNode<T> current = this;
        while (current != null) {
            current.nestedChildrenCount++;
            current = current.parent;
        }
    }

    /**
     * Returns the data associated with this node.
     *
     * @return The data of this node, or null if no data is set.
     */
    public T getData() {
        return data;
    }

    /**
     * Sets the data associated with this node.
     *
     * @param data The data to set.
     */
    public void setData(T data) {
        this.data = data;
    }

    /**
     * Returns the key associated with this node.
     *
     * @return The key of this node.
     */
    public String getKey() {
        return key;
    }

    /**
     * Returns the count of all nested children of this node.
     *
     * @return The nested children count.
     */
    public int getNestedChildrenCount() {
        return nestedChildrenCount;
    }

    /**
     * Returns the parent node of this node.
     *
     * @return The parent node, or null if this is the root node.
     */
    public TrieNode<T> getParent() {
        return parent;
    }

    /**
     * Returns the number of direct children of this node.
     *
     * @return The number of direct children.
     */
    public int size() {
        return children.size();
    }
}
