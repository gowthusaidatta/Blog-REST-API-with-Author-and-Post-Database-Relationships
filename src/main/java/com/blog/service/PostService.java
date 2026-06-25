package com.blog.service;

import com.blog.dto.AuthorNestedResponse;
import com.blog.dto.PostRequest;
import com.blog.dto.PostResponse;
import com.blog.entity.Author;
import com.blog.entity.Post;
import com.blog.exception.InvalidAuthorException;
import com.blog.exception.ResourceNotFoundException;
import com.blog.repository.AuthorRepository;
import com.blog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final AuthorRepository authorRepository;

    // Constructor injection only
    public PostService(PostRepository postRepository, AuthorRepository authorRepository) {
        this.postRepository = postRepository;
        this.authorRepository = authorRepository;
    }

    @Transactional
    public PostResponse createPost(PostRequest request) {
        Author author = authorRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new InvalidAuthorException("Author does not exist"));

        Post post = Post.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .author(author)
                .build();

        Post savedPost = postRepository.save(post);
        return mapToPostResponse(savedPost);
    }

    public List<PostResponse> getAllPosts(Long authorId) {
        List<Post> posts;
        if (authorId != null) {
            // Eager loading filter query
            posts = postRepository.findAllByAuthorIdWithAuthor(authorId);
        } else {
            // Eager loading find all query
            posts = postRepository.findAllWithAuthor();
        }
        return posts.stream()
                .map(this::mapToPostResponse)
                .collect(Collectors.toList());
    }

    public PostResponse getPostById(Long id) {
        Post post = postRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with ID: " + id));
        return mapToPostResponse(post);
    }

    @Transactional
    public PostResponse updatePost(Long id, PostRequest request) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with ID: " + id));

        Author author = authorRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new InvalidAuthorException("Author does not exist"));

        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setAuthor(author);

        Post updatedPost = postRepository.save(post);
        return mapToPostResponse(updatedPost);
    }

    @Transactional
    public void deletePost(Long id) {
        if (!postRepository.existsById(id)) {
            throw new ResourceNotFoundException("Post not found with ID: " + id);
        }
        postRepository.deleteById(id);
    }

    private PostResponse mapToPostResponse(Post post) {
        AuthorNestedResponse authorNested = AuthorNestedResponse.builder()
                .name(post.getAuthor().getName())
                .email(post.getAuthor().getEmail())
                .build();

        return PostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .content(post.getContent())
                .authorId(post.getAuthor().getId())
                .author(authorNested)
                .build();
    }
}
