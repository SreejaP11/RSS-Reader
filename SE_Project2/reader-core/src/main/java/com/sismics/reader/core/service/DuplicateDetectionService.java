package com.sismics.reader.core.service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.codehaus.jettison.json.JSONObject;
import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONException;
import com.sismics.reader.core.dao.jpa.dto.UserArticleDto;

/**
 * Service for detecting duplicate articles using Google Gemini API with NER and keyword-based matching.
 */
public class DuplicateDetectionService {
    private static final String GEMINI_API_KEY = "AIzaSyDFCxjSAoci554yHo6XTA4ORN3GHWLkisA";
    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent?key=" + GEMINI_API_KEY;

    /**
     * Checks if two articles are duplicates based on NER, keyword matching, and semantic similarity.
     *
     * @param article1 First article
     * @param article2 Second article
     * @return Similarity score (0 to 1)
     * @throws IOException If API call fails
     * @throws JSONException If JSON processing fails
     */
    public double checkDuplicate(UserArticleDto article1, UserArticleDto article2) throws IOException, JSONException {
        // Extract text content
        String content1 = article1.getArticleTitle() + " " + (article1.getArticleDescription() != null ? article1.getArticleDescription() : "");
        String content2 = article2.getArticleTitle() + " " + (article2.getArticleDescription() != null ? article2.getArticleDescription() : "");

        // Step 1: Named Entity Recognition (NER) based duplicate detection
        if (performNERCheck(content1, content2)) {
            return 1.0; // If key entities match exactly, articles are duplicates
        }

        // Step 2: Keyword-based similarity check
        if (performKeywordCheck(content1, content2)) {
            return 0.85; // High similarity, but not exactly the same
        }

        // Step 3: Semantic matching using Gemini API
        return getSemanticSimilarity(content1, content2);
    }

    /**
     * Performs Named Entity Recognition (NER) to compare key entities.
     * Uses regex for basic entity extraction (names, dates, locations).
     */
    private boolean performNERCheck(String text1, String text2) {
        Set<String> entities1 = extractEntities(text1);
        Set<String> entities2 = extractEntities(text2);
        return !entities1.isEmpty() && entities1.equals(entities2);
    }

    /**
     * Extracts entities (basic NER) using regex-based pattern matching.
     */
    private Set<String> extractEntities(String text) {
        Set<String> entities = new HashSet<>();
        Pattern pattern = Pattern.compile("\\b[A-Z][a-z]+(?:\\s[A-Z][a-z]+)*\\b"); // Matches capitalized words (names, places)
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            entities.add(matcher.group().toLowerCase());
        }
        return entities;
    }

    /**
     * Checks keyword-based similarity between two articles using Jaccard similarity.
     */
    private boolean performKeywordCheck(String text1, String text2) {
        Set<String> words1 = new HashSet<>(Arrays.asList(text1.toLowerCase().split("\\s+")));
        Set<String> words2 = new HashSet<>(Arrays.asList(text2.toLowerCase().split("\\s+")));

        Set<String> intersection = new HashSet<>(words1);
        intersection.retainAll(words2);

        double jaccardIndex = (double) intersection.size() / (words1.size() + words2.size() - intersection.size());
        return jaccardIndex > 0.5; // Threshold for similarity
    }

    /**
     * Calls the Gemini API for semantic similarity.
     */
    private double getSemanticSimilarity(String content1, String content2) throws IOException, JSONException {
        // Prepare API request
        String prompt = String.format(
            "Compare these two articles and provide a similarity score between 0 and 1. " +
            "Only respond with a number.\n\nArticle 1: %s\n\nArticle 2: %s",
            content1, content2
        );

        JSONObject requestBody = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject userMessage = new JSONObject();
        userMessage.put("role", "user");
        JSONArray parts = new JSONArray();
        parts.put(new JSONObject().put("text", prompt));
        userMessage.put("parts", parts);
        contents.put(userMessage);
        requestBody.put("contents", contents);

        // Send API request
        URL url = new URL(GEMINI_API_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        conn.getOutputStream().write(requestBody.toString().getBytes(StandardCharsets.UTF_8));

        // Handle API response
        Scanner scanner;
        if (conn.getResponseCode() == 200) {
            scanner = new Scanner(conn.getInputStream());
        } else {
            System.err.println("Gemini API Error: " + conn.getResponseCode() + " - " + conn.getResponseMessage());
            return 0.0;
        }

        StringBuilder response = new StringBuilder();
        while (scanner.hasNext()) {
            response.append(scanner.nextLine());
        }
        scanner.close();

        // Parse response
        JSONObject jsonResponse = new JSONObject(response.toString());
        return parseSimilarityScore(jsonResponse);
    }

    /**
     * Extracts similarity score from Gemini API response.
     */
    private double parseSimilarityScore(JSONObject jsonResponse) throws JSONException {
        if (jsonResponse.has("candidates")) {
            JSONArray candidates = jsonResponse.getJSONArray("candidates");
            if (candidates.length() != 0) {
                JSONObject candidate = candidates.getJSONObject(0);
                if (candidate.has("content")) {
                    JSONObject content = candidate.getJSONObject("content");
                    if (content.has("parts")) {
                        JSONArray responseParts = content.getJSONArray("parts");
                        if (responseParts.length() != 0) {
                            JSONObject responsePart = responseParts.getJSONObject(0);
                            if (responsePart.has("text")) {
                                try {
                                    double score = Double.parseDouble(responsePart.getString("text").trim());
                                    return Math.max(0.0, Math.min(1.0, score));
                                } catch (NumberFormatException e) {
                                    System.err.println("Error parsing similarity score: " + e.getMessage());
                                    return 0.0;
                                }
                            }
                        }
                    }
                }
            }
        }
        return 0.0;
    }
}
