package com.hamgae.course.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CourseCoverResourceTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("등록된 모든 커버와 사진 출처를 JWT 없이 조회할 수 있다")
    void publicImages() throws Exception {
        String credits = mvc.perform(get("/images/courses/credits.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(CourseCoverImages.PATHS).hasSize(5).doesNotHaveDuplicates();
        for (String path : CourseCoverImages.PATHS) {
            byte[] bytes = mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                    .andReturn().getResponse().getContentAsByteArray();
            var image = ImageIO.read(new ByteArrayInputStream(bytes));
            assertThat(image).isNotNull();
            assertThat(image.getWidth() * 9).isEqualTo(image.getHeight() * 16);
            assertThat(credits).contains(path.substring(path.lastIndexOf('/') + 1));
        }
    }
}
