package org.example;

import org.example.controllers.ReviewController;
import org.example.daos.ReviewDao;
import org.example.models.Review;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReviewControllerTest {

    private ReviewDao reviewDao;
    private ReviewController controller;

    @BeforeEach
    void setup() {
        reviewDao = mock(ReviewDao.class);
        controller = new ReviewController(reviewDao);
    }

    @Test
    void ownerCanDeleteOwnReview() {
        Review review = new Review();
        review.setId(10);
        review.setOwnerUsername("alice");

        when(reviewDao.getReviewById(10)).thenReturn(review);

        Principal principal = () -> "alice";
        var auth = new UsernamePasswordAuthenticationToken("alice", null, List.of(new SimpleGrantedAuthority("USER")));

        assertDoesNotThrow(() -> controller.deleteReview(10, principal, auth));
        verify(reviewDao).deleteReview(10);
    }

    @Test
    void nonOwnerNonAdminCannotDeleteReview() {
        Review review = new Review();
        review.setId(10);
        review.setOwnerUsername("alice");

        when(reviewDao.getReviewById(10)).thenReturn(review);

        Principal principal = () -> "bob";
        var auth = new UsernamePasswordAuthenticationToken("bob", null, List.of(new SimpleGrantedAuthority("USER")));

        assertThrows(ResponseStatusException.class, () -> controller.deleteReview(10, principal, auth));
        verify(reviewDao, never()).deleteReview(anyInt());
    }

    @Test
    void adminCanDeleteAnyReview() {
        Review review = new Review();
        review.setId(10);
        review.setOwnerUsername("alice");

        when(reviewDao.getReviewById(10)).thenReturn(review);

        Principal principal = () -> "admin";
        var auth = new UsernamePasswordAuthenticationToken("admin", null, List.of(new SimpleGrantedAuthority("ADMIN")));

        assertDoesNotThrow(() -> controller.deleteReview(10, principal, auth));
        verify(reviewDao).deleteReview(10);
    }
}
