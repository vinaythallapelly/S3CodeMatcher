package org.example;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;

import java.util.Collection;

public class AhoCorasickExample {

    public static void main(String[] args) {
        // Define keywords
        String[] keywords = {"java", "code", "JavaScript", "developer", "openAI", "java code"};

        // Build the trie with required configurations
        Trie trie = Trie.builder()
                .addKeywords(keywords)
                .ignoreCase()             // Case-insensitive
                .onlyWholeWords()         // Match whole words
                .build();

        // Input string to search in
        String input = "The Java developer wrote JavaScript code. openai is cool. Try writing some java code!";

        // Run parser
        Collection<Emit> matches = trie.parseText(input);

        // Print matches
        for (Emit emit : matches) {
            System.out.printf("✅ Found: %-15s [start=%d, end=%d]%n",
                    emit.getKeyword(), emit.getStart(), emit.getEnd());
        }
    }
}
