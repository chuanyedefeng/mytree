package com.fyrtrain.mytree;

import java.util.*;

/**
 * B+树
 */
public class MyBPlusTree {

    public Node root;
    public int order;

    public MyBPlusTree(int order) {
        this.order = order;
        root = null;
    }

    // B+树基类节点
    public static abstract class Node {
        public List<Integer> keys = new ArrayList<>();
        public boolean isLeaf;

        // 查找插入位置
        public int findIndexByKey(int key) {
            int left = 0;
            int right = keys.size() - 1;
            while (left <= right) {
                int mid = left + (right - left) / 2;
                if (keys.get(mid) == key) {
                    return mid;
                } else if (keys.get(mid) < key) {
                    left = mid + 1;
                }  else {
                    right = mid - 1;
                }
            }
            return left;
        }
    }

    public static class InternalNode extends Node {
        public List<Node> children = new ArrayList<>();

        InternalNode() {
            this.isLeaf = false;
        }
    }

    // 叶子结点
    public static class LeafNode extends Node {
        public List<String> values = new ArrayList<>();
        public LeafNode next;

        LeafNode() {
            this.isLeaf = true;
        }
    }


    // 插入
    public void insert(int key, String value) {
        if (root == null) {
            LeafNode leaf = new LeafNode();
            leaf.keys.add(key);
            leaf.values.add(value);
            root = leaf;
            return;
        }

        Node current = root;
        // 向下找合适的叶子结点
        // path记录路径，indices记录下标
        // keys:[1,5,10,15,20]
        // children:[0,1][3,4,5][9,10]
        Stack<Node> path = new Stack<>();
        Stack<Integer> indices = new Stack<>();
        while(!current.isLeaf) {
            path.push(current);
            int index = current.findIndexByKey(key);
            indices.push(index);
            current = ((InternalNode) current).children.get(index);
        }

        // 叶子结点，执行插入
        LeafNode leaf = (LeafNode) current;
        int index = leaf.findIndexByKey(key);
        leaf.keys.add(index, key);
        leaf.values.add(index, value);

        // 检查是否溢出
        if (leaf.keys.size() > order - 1) {
            splitLeafNode(leaf, path, indices);
        }
    }

    // 分裂叶子结点
    public void splitLeafNode(LeafNode leaf, Stack<Node> path, Stack<Integer> indices) {
        // 计算分裂点
        int splitIndex = order / 2;
        LeafNode newLeaf = new LeafNode();

        // 创建新的右兄弟子节点
        newLeaf.keys.addAll(leaf.keys.subList(splitIndex, leaf.keys.size()));
        newLeaf.values.addAll(leaf.values.subList(splitIndex, leaf.values.size()));

        // 更新原叶子节点
        leaf.keys.subList(splitIndex, leaf.keys.size()).clear();
        leaf.values.subList(splitIndex, leaf.values.size()).clear();

        // 维护叶子链表
        newLeaf.next = leaf.next;
        leaf.next = newLeaf;

        // 提升的键是右兄弟节点的第一个key
        Integer promoteKey = newLeaf.keys.get(0);
        // 分裂的是根节点
        if (path.isEmpty()) {
            InternalNode newRoot = new InternalNode();
            newRoot.keys.add(promoteKey);
            newRoot.children.add(leaf);
            newRoot.children.add(newLeaf);
            root = newRoot;
        }
    }

    public String search(int key) {
        if (root == null) return null;
        
        Node current = root;
        // 向下找到叶子结点
        while(!current.isLeaf) {
            InternalNode internalNode = (InternalNode) current;
            int index = internalNode.findIndexByKey(key);
            current = ((InternalNode) current).children.get(index);
        }
        
        LeafNode leaf = (LeafNode) current;
        int index = leaf.findIndexByKey(key);
        if (index < leaf.keys.size() && leaf.keys.get(index) == key) {
            return leaf.values.get(index);
        }
        return null;
    }


    // 将分裂的键插入到父节点中
    public void insertIntoParent(int promoteKey, Stack<Node> path, Stack<Integer> indices, Node leaf) {
        InternalNode parent = (InternalNode) path.pop();
        int index = indices.pop();

        parent.keys.add(index, promoteKey);
        parent.children.add(index+1, leaf);

        if(parent.keys.size() > order - 1) {
            splitInternalNode(parent, path, indices);
        }
    }

    // 分裂内部节点
    public void splitInternalNode(InternalNode node, Stack<Node> path, Stack<Integer> indices) {
        int splitIndex = order / 2;
        int promoteKey = node.keys.get(splitIndex);
        
        InternalNode newInternal = new InternalNode();
        newInternal.keys.addAll(node.keys.subList(splitIndex + 1, node.keys.size()));
        newInternal.children.addAll(node.children.subList(splitIndex+1, node.children.size()));
        
        node.keys.subList(splitIndex, node.keys.size()).clear();
        node.children.subList(splitIndex+1, node.children.size()).clear();
        
        if (path.isEmpty()) {
            InternalNode newRoot = new InternalNode();
            newRoot.keys.add(promoteKey);
            newRoot.children.add(node);
            newRoot.children.add(newInternal);
        } else {
            insertIntoParent(promoteKey, path, indices, newInternal);
        }
    }
    
    // 范围查询
    public List<Map.Entry<Integer, String>> rangeQuery(int startKey, int endKey) {
        if (root == null) {
            return new  ArrayList<>();
        }
        
        List<Map.Entry<Integer, String>> results = new ArrayList<>();
        Node current = root;
        while(!current.isLeaf) {
            InternalNode internalNode = (InternalNode) current;
            int index = internalNode.findIndexByKey(startKey);
            current = ((InternalNode) current).children.get(index);
        }
        
        LeafNode leaf = (LeafNode) current;
        
        while(leaf != null) {
            for(int i = 0;i < leaf.values.size();i++) {
                int key = leaf.keys.get(i);
                if (key > endKey) break;

                if (key >= startKey) {
                    results.add(new AbstractMap.SimpleEntry<>(key, leaf.values.get(i)));
                }
            }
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
        MyBPlusTree tree = new MyBPlusTree(4);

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
