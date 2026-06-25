package com.blog.service;

import com.blog.dto.AuthorNestedResponse;
import com.blog.dto.AuthorRequest;
import com.blog.dto.AuthorResponse;
import com.blog.dto.PostResponse;
import com.blog.entity.Author;
import com.blog.entity.Post;
import com.blog.exception.DuplicateEmailException;
import com.blog.exception.ResourceNotFoundException;
import com.blog.repository.AuthorRepository;
import com.blog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final PostRepository postRepository;

    // Constructor injection only
    public AuthorService(AuthorRepository authorRepository, PostRepository postRepository) {
        this.authorRepository = authorRepository;
        this.postRepository = postRepository;
    }

    @Transactional
    public AuthorResponse createAuthor(AuthorRequest request) {
        if (authorRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email already exists: " + request.getEmail());
        }

        Author author = Author.builder()
                .name(request.getName())
                .email(request.getEmail())
                .build();

        Author savedAuthor = authorRepository.save(author);
        return mapToAuthorResponse(savedAuthor);
    }

    public List<AuthorResponse> getAllAuthors() {
        return authorRepository.findAll().stream()
                .map(this::mapToAuthorResponse)
                .collect(Collectors.toList());
    }

    public AuthorResponse getAuthorById(Long id) {
        Author author = authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author not found with ID: " + id));
        return mapToAuthorResponse(author);
    }

    @Transactional
    public AuthorResponse updateAuthor(Long id, AuthorRequest request) {
        Author author = authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author not found with ID: " + id));

        // Check if updating email to one that already exists for another author
        if (!author.getEmail().equalsIgnoreCase(request.getEmail()) &&
                authorRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email already exists: " + request.getEmail());
        }

        author.setName(request.getName());
        author.setEmail(request.getEmail());

        Author updatedAuthor = authorRepository.save(author);
        return mapToAuthorResponse(updatedAuthor);
    }

    @Transactional
    public void deleteAuthor(Long id) {
        if (!authorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Author not found with ID: " + id);
        }
        authorRepository.deleteById(id);
    }

    public List<PostResponse> getPostsByAuthorId(Long authorId) {
        // First check if the author exists
        if (!authorRepository.existsById(authorId)) {
            throw new ResourceNotFoundException("Author not found with ID: " + authorId);
        }

        // Retrieve all posts by this author with eager loading
        List<Post> posts = postRepository.findAllByAuthorIdWithAuthor(authorId);
        return posts.stream()
                .map(this::mapToPostResponse)
                .collect(Collectors.toList());
    }

    private AuthorResponse mapToAuthorResponse(Author author) {
        return AuthorResponse.builder()
                .id(author.getId())
                .name(author.getName())
                .email(author.getEmail())
                .build();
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
