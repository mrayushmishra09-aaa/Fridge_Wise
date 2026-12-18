package com.example.fridgewise.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppExecutor {
    private static ExecutorService testExecutor = null;

    public static ExecutorService newSingleThreadExecutor() {
        if (testExecutor != null) {
            return testExecutor;
        }
        return Executors.newSingleThreadExecutor();
    }

    public static void setTestExecutor(ExecutorService executor) {
        testExecutor = executor;
    }
}
