package com.fyrtrain.mytree;

/**
 * B+树实现
 */
import java.util.*;

public class BPlusTree {
    // B+树的阶（每个节点最多包含的子节点数）
    private static final int ORDER = 4;
    // 节点中键的最小数量（ceil(ORDER/2) - 1）
    private static final int MIN_KEYS = (int) Math.ceil(ORDER / 2.0) - 1;

    // B+树节点抽象基类
    private abstract static class Node {
        List<Integer> keys = new ArrayList<>();
        boolean isLeaf;

        // 在节点中查找键应插入或查找的位置
        int findKeyIndex(int key) {
            int left = 0;
            int right = keys.size() - 1;

            while (left <= right) {
                int mid = left + (right - left) / 2;
                if (keys.get(mid) == key) {
                    return mid;
                } else if (keys.get(mid) < key) {
                    left = mid + 1;
                } else {
                    right = mid - 1;
                }
            }
            return left;
        }
    }

    // 内部节点（非叶子节点）
    private static class InternalNode extends Node {
        List<Node> children = new ArrayList<>();

        InternalNode() {
            isLeaf = false;
        }
    }

    // 叶子节点
    private static class LeafNode extends Node {
        List<String> values = new ArrayList<>();
        LeafNode next; // 指向下一个叶子节点的指针

        LeafNode() {
            isLeaf = true;
            next = null;
        }
    }

    private Node root;

    public BPlusTree() {
        root = null;
    }

    // 插入键值对
    public void insert(int key, String value) {
        if (root == null) {
            // 树为空，创建根叶子节点
            LeafNode leaf = new LeafNode();
            leaf.keys.add(key);
            leaf.values.add(value);
            root = leaf;
            return;
        }

        // 查找插入位置并记录路径（用于分裂后向上传播）
        Stack<Node> path = new Stack<>();
        Stack<Integer> indices = new Stack<>();
        Node current = root;

        // 向下遍历找到合适的叶子节点
        while (!current.isLeaf) {
            path.push(current);
            InternalNode internal = (InternalNode) current;
            int idx = internal.findKeyIndex(key);
            indices.push(idx);
            current = internal.children.get(idx);
        }

        // 现在current是叶子节点
        LeafNode leaf = (LeafNode) current;
        int idx = leaf.findKeyIndex(key);
        leaf.keys.add(idx, key);
        leaf.values.add(idx, value);

        // 检查叶子节点是否溢出
        if (leaf.keys.size() > ORDER - 1) {
            splitLeafNode(leaf, path, indices);
        }
    }

    // 分裂叶子节点
    private void splitLeafNode(LeafNode leaf, Stack<Node> path, Stack<Integer> indices) {
        // 计算分裂点
        int splitIdx = ORDER / 2;

        // 创建新的右兄弟叶子节点
        LeafNode newLeaf = new LeafNode();
        newLeaf.keys.addAll(leaf.keys.subList(splitIdx, leaf.keys.size()));
        newLeaf.values.addAll(leaf.values.subList(splitIdx, leaf.values.size()));

        // 更新原叶子节点
        leaf.keys.subList(splitIdx, leaf.keys.size()).clear();
        leaf.values.subList(splitIdx, leaf.values.size()).clear();

        // 维护叶子链表
        newLeaf.next = leaf.next;
        leaf.next = newLeaf;

        // 提升的键是新右兄弟节点的第一个键
        int promoteKey = newLeaf.keys.get(0);

        // 如果分裂的是根节点
        if (path.isEmpty()) {
            // 创建新的根节点
            InternalNode newRoot = new InternalNode();
            newRoot.keys.add(promoteKey);
            newRoot.children.add(leaf);
            newRoot.children.add(newLeaf);
            root = newRoot;
        } else {
            // 将提升的键和指向新叶子的指针插入到父节点
            insertIntoParent(path, indices, promoteKey, newLeaf);
        }
    }

    // 将键和节点插入到父节点
    private void insertIntoParent(Stack<Node> path, Stack<Integer> indices, int key, Node child) {
        Node parent = path.pop();
        int idx = indices.pop();

        // 在父节点中插入键和子节点
        parent.keys.add(idx, key);
        ((InternalNode) parent).children.add(idx + 1, child);

        // 检查父节点是否溢出
        if (parent.keys.size() > ORDER - 1) {
            splitInternalNode(parent, path, indices);
        }
    }

    // 分裂内部节点
    private void splitInternalNode(Node node, Stack<Node> path, Stack<Integer> indices) {
        // 计算分裂点
        int splitIdx = ORDER / 2;
        int promoteKey = node.keys.get(splitIdx);

        // 创建新的右兄弟内部节点
        InternalNode newInternal = new InternalNode();
        newInternal.keys.addAll(node.keys.subList(splitIdx + 1, node.keys.size()));
        newInternal.children.addAll(((InternalNode) node).children.subList(splitIdx + 1,
                ((InternalNode) node).children.size()));

        // 更新原节点
        node.keys.subList(splitIdx, node.keys.size()).clear();
        ((InternalNode) node).children.subList(splitIdx + 1,
                ((InternalNode) node).children.size()).clear();

        // 如果分裂的是根节点
        if (path.isEmpty()) {
            // 创建新的根节点
            InternalNode newRoot = new InternalNode();
            newRoot.keys.add(promoteKey);
            newRoot.children.add(node);
            newRoot.children.add(newInternal);
            root = newRoot;
        } else {
            // 将提升的键和指向新内部节点的指针插入到父节点
            insertIntoParent(path, indices, promoteKey, newInternal);
        }
    }

    // 搜索键对应的值
    public String search(int key) {
        if (root == null) return null;

        Node current = root;
        // 向下搜索直到叶子节点
        while (!current.isLeaf) {
            InternalNode internal = (InternalNode) current;
            int idx = internal.findKeyIndex(key);
            current = internal.children.get(idx);
        }

        // 在叶子节点中查找键
        LeafNode leaf = (LeafNode) current;
        int idx = leaf.findKeyIndex(key);
        if (idx < leaf.keys.size() && leaf.keys.get(idx) == key) {
            return leaf.values.get(idx);
        }
        return null;
    }

    // 范围查询 [startKey, endKey]
    public List<Map.Entry<Integer, String>> rangeQuery(int startKey, int endKey) {
        List<Map.Entry<Integer, String>> results = new ArrayList<>();
        if (root == null) return results;

        // 找到 startKey 所在的叶子节点
        Node current = root;
        while (!current.isLeaf) {
            InternalNode internal = (InternalNode) current;
            int idx = internal.findKeyIndex(startKey);
            current = internal.children.get(idx);
        }
        LeafNode leaf = (LeafNode) current;

        // 在叶子节点中开始扫描
        while (leaf != null) {
            for (int i = 0; i < leaf.keys.size(); i++) {
                int key = leaf.keys.get(i);
                // 如果键超出范围上限，结束查询
                if (key > endKey) {
                    return results;
                }
                // 如果键在范围内，加入结果
                if (key >= startKey) {
                    results.add(new AbstractMap.SimpleEntry<>(key, leaf.values.get(i)));
                }
            }
            // 移动到链表中的下一个叶子节点
            leaf = leaf.next;
        }
        return results;
    }

    // 可视化B+树结构
    public void visualize() {
        if (root == null) {
            System.out.println("Tree is empty.");
            return;
        }

        Queue<Node> queue = new LinkedList<>();
        queue.add(root);
        int level = 0;

        while (!queue.isEmpty()) {
            System.out.print("Level " + level + ": ");
            int levelSize = queue.size();

            for (int i = 0; i < levelSize; i++) {
                Node node = queue.poll();

                // 打印节点内容
                System.out.print("[");
                for (int j = 0; j < node.keys.size(); j++) {
                    System.out.print(node.keys.get(j));
                    if (j < node.keys.size() - 1) System.out.print(", ");
                }
                System.out.print("]");

                // 如果是内部节点，将其子节点加入队列
                if (!node.isLeaf) {
                    InternalNode internal = (InternalNode) node;
                    for (Node child : internal.children) {
                        queue.add(child);
                    }
                }

                if (i < levelSize - 1) System.out.print(" | ");
            }

            System.out.println();
            level++;
        }
    }

    // 打印所有叶子节点（按顺序）
    public void printLeafNodes() {
        if (root == null) return;

        // 找到最左边的叶子节点
        Node current = root;
        while (!current.isLeaf) {
            current = ((InternalNode) current).children.get(0);
        }

        LeafNode leaf = (LeafNode) current;
        int sequence = 1;

        System.out.println("Leaf Nodes (in order):");
        while (leaf != null) {
            System.out.print("Leaf " + sequence + ": [");
            for (int i = 0; i < leaf.keys.size(); i++) {
                System.out.print(leaf.keys.get(i) + ":" + leaf.values.get(i));
                if (i < leaf.keys.size() - 1) System.out.print(", ");
            }
            System.out.println("]");
            leaf = leaf.next;
            sequence++;
        }
    }

    public static void main(String[] args) {
        BPlusTree tree = new BPlusTree();

        // 插入一些示例数据
        tree.insert(5, "Five");
        tree.insert(10, "Ten");
        tree.insert(15, "Fifteen");
        tree.insert(20, "Twenty");
        tree.insert(25, "TwentyFive");
        tree.insert(30, "Thirty");
        tree.insert(35, "ThirtyFive");
        tree.insert(1, "One");
        tree.insert(3, "Three");
        tree.insert(7, "Seven");
        tree.insert(17, "Seventeen");
        tree.insert(27, "TwentySeven");
        tree.insert(22, "TwentyTwo");
        tree.insert(12, "Twelve");
        tree.insert(8, "Eight");

        // 可视化树结构
        System.out.println("B+ Tree Structure:");
        tree.visualize();
        System.out.println();

        // 打印所有叶子节点
        tree.printLeafNodes();
        System.out.println();

        // 执行搜索
        System.out.println("Search Results:");
        System.out.println("Search key 15: " + tree.search(15)); // Fifteen
        System.out.println("Search key 8: " + tree.search(8));   // Eight
        System.out.println("Search key 100: " + tree.search(100)); // null
        System.out.println();

        // 执行范围查询
        System.out.println("Range Query [10, 27]:");
        List<Map.Entry<Integer, String>> results = tree.rangeQuery(10, 27);
        for (Map.Entry<Integer, String> entry : results) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
    }
}