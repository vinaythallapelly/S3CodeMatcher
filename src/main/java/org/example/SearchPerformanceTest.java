package org.example;

import java.util.*;

public class SearchPerformanceTest {
    public static void main(String[] args) {
        int size = 20000000; // 1 million elements
        List<Integer> arrayList = new ArrayList<>();
        Set<Integer> hashSet = new HashSet<>();
        Map<Integer, String> hashMap = new HashMap<>();

        // Populate the collections
        for (int i = 0; i < size; i++) {
            arrayList.add(i);
            hashSet.add(i);
            hashMap.put(i, "Value" + i);
        }

        int searchValue = size - 1; // search last element (worst case for list)

        // Search in ArrayList
        long start = System.currentTimeMillis();
        boolean foundList = arrayList.contains(searchValue);
        long end = System.currentTimeMillis();
        System.out.println("ArrayList search: " + (end - start) + " ms, found: " + foundList);

        // Search in HashSet
        start = System.currentTimeMillis();
        boolean foundSet = hashSet.contains(searchValue);
        end = System.currentTimeMillis();
        System.out.println("HashSet search: " + (end - start) + " ms, found: " + foundSet);

        // Search in HashMap
        start = System.currentTimeMillis();
        boolean foundMap = hashMap.containsKey(searchValue);
        end = System.currentTimeMillis();
        System.out.println("HashMap search: " + (end - start) + " ms, found: " + foundMap);
    }
}
