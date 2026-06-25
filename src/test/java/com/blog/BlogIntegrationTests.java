package com.blog;

import com.blog.dto.AuthorRequest;
import com.blog.dto.PostRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class BlogIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Long authorId;
    private Long postId;

    @BeforeEach
    public void setUp() throws Exception {
        // Setup initial database state before each test
        // Create an author
        AuthorRequest authorRequest = AuthorRequest.builder()
                .name("John Doe")
                .email("john.doe@example.com")
                .build();

        String authorResponseStr = mockMvc.perform(post("/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authorRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("John Doe")))
                .andExpect(jsonPath("$.email", is("john.doe@example.com")))
                .andReturn().getResponse().getContentAsString();

        authorId = objectMapper.readTree(authorResponseStr).get("id").asLong();

        // Create a post for that author
        PostRequest postRequest = PostRequest.builder()
                .title("Spring Boot Eager Loading")
                .content("Detailed explanation of JOIN FETCH in JPQL.")
                .authorId(authorId)
                .build();

        String postResponseStr = mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(postRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("Spring Boot Eager Loading")))
                .andExpect(jsonPath("$.content", is("Detailed explanation of JOIN FETCH in JPQL.")))
                .andExpect(jsonPath("$.author_id", is(authorId.intValue())))
                .andExpect(jsonPath("$.author.name", is("John Doe")))
                .andExpect(jsonPath("$.author.email", is("john.doe@example.com")))
                .andReturn().getResponse().getContentAsString();

        postId = objectMapper.readTree(postResponseStr).get("id").asLong();
    }

    @Test
    public void testAuthorCRUD() throws Exception {
        // 1. Get Author
        mockMvc.perform(get("/authors/" + authorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("John Doe")))
                .andExpect(jsonPath("$.email", is("john.doe@example.com")));

        // 2. Update Author
        AuthorRequest updateRequest = AuthorRequest.builder()
                .name("John Updated")
                .email("john.updated@example.com")
                .build();

        mockMvc.perform(put("/authors/" + authorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("John Updated")))
                .andExpect(jsonPath("$.email", is("john.updated@example.com")));

        // 3. Delete Author
        mockMvc.perform(delete("/authors/" + authorId))
                .andExpect(status().isNoContent());

        // 4. Get Deleted Author (should be 404)
        mockMvc.perform(get("/authors/" + authorId))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testPostCRUD() throws Exception {
        // 1. Get Post (should resolve N+1 using eager loading)
        mockMvc.perform(get("/posts/" + postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Spring Boot Eager Loading")))
                .andExpect(jsonPath("$.author.name", is("John Doe")));

        // 2. Update Post
        PostRequest updateRequest = PostRequest.builder()
                .title("Updated Title")
                .content("Updated content here.")
                .authorId(authorId)
                .build();

        mockMvc.perform(put("/posts/" + postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Updated Title")))
                .andExpect(jsonPath("$.content", is("Updated content here.")));

        // 3. Delete Post
        mockMvc.perform(delete("/posts/" + postId))
                .andExpect(status().isNoContent());

        // 4. Get Deleted Post (should be 404)
        mockMvc.perform(get("/posts/" + postId))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testDuplicateEmailRejection() throws Exception {
        // Attempt to create another author with the same email
        AuthorRequest duplicateRequest = AuthorRequest.builder()
                .name("Jane Doe")
                .email("john.doe@example.com")
                .build();

        mockMvc.perform(post("/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsStringIgnoringCase("email already exists")));
    }

    @Test
    public void testInvalidAuthorRejection() throws Exception {
        // Attempt to create a post with a non-existent author ID
        PostRequest invalidPostRequest = PostRequest.builder()
                .title("Ghost Post")
                .content("No author writes this.")
                .authorId(99999L)
                .build();

        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidPostRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Author does not exist")));
    }

    @Test
    public void testFilteringByAuthorId() throws Exception {
        // Retrieve posts filtered by author_id
        mockMvc.perform(get("/posts?author_id=" + authorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].author_id", is(authorId.intValue())));

        // Retrieve posts filtered by a different author_id
        mockMvc.perform(get("/posts?author_id=88888"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    public void testNestedRouteGetPostsByAuthorId() throws Exception {
        // Retrieve posts under nested route GET /authors/{id}/posts
        mockMvc.perform(get("/authors/" + authorId + "/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(postId.intValue())));

        // Retrieve posts for non-existent author ID (should be 404)
        mockMvc.perform(get("/authors/88888/posts"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testCascadeDelete() throws Exception {
        // Deleting the author must automatically remove all posts belonging to that author
        mockMvc.perform(delete("/authors/" + authorId))
                .andExpect(status().isNoContent());

        // Check if post is deleted (should return 404 Not Found)
        mockMvc.perform(get("/posts/" + postId))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testNotFoundHandling() throws Exception {
        // Fetch non-existent author (404)
        mockMvc.perform(get("/authors/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        // Fetch non-existent post (404)
        mockMvc.perform(get("/posts/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }
}
