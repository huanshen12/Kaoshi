package com.zhao.quiz.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RecordAnswerCodec {

    private static final ObjectMapper mapper = new ObjectMapper();

    private RecordAnswerCodec() {
    }

    public static String encode(List<String> answers) {
        try {
            return mapper.writeValueAsString(answers == null ? Collections.emptyList() : answers);
        } catch (Exception e) {
            return answers == null ? "" : String.join(",", answers);
        }
    }

    public static List<String> decode(String answers) {
        if (answers == null || answers.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String trimmed = answers.trim();
        if (trimmed.startsWith("[")) {
            try {
                return mapper.readValue(trimmed, new TypeReference<List<String>>() {
                });
            } catch (Exception ignored) {
                return new ArrayList<>(Arrays.asList(answers.split(",", -1)));
            }
        }
        return new ArrayList<>(Arrays.asList(answers.split(",", -1)));
    }

    public static List<String> decodeAndPad(String answers, int size) {
        List<String> result = decode(answers);
        while (result.size() < size) {
            result.add("");
        }
        return result;
    }
}
