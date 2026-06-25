package com.blog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostResponse {
    private Long id;
    private String title;
    private String content;

    @JsonProperty("author_id")
    private Long authorId;

    private AuthorNestedResponse author;
}
