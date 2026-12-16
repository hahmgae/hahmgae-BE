package com.hamgae.course.util;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class CourseCoverImages {

    // 새 이미지는 static/images/courses에 넣고 credits.html에 출처를 함께 기록한다.
    static final List<String> PATHS = List.of(
            "/images/courses/dobong-1.jpg",
            "/images/courses/dobong-2.jpg",
            "/images/courses/dobong-3.jpg",
            "/images/courses/dobong-4.jpg",
            "/images/courses/dobong-5.jpg"
    );

    private CourseCoverImages() {}

    public static String randomPath() {
        return PATHS.get(ThreadLocalRandom.current().nextInt(PATHS.size()));
    }

    // 이전 코스는 DB를 갱신하지 않고 목록과 상세에 동일한 기본 이미지를 표시한다.
    public static String displayPath(String storedPath) {
        return storedPath == null || storedPath.isBlank() ? PATHS.getFirst() : storedPath;
    }
}
