package com.blog.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthorNestedResponse {
    private String name;
    private String email;
}
