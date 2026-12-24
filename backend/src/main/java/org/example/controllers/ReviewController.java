package org.example.controllers;

import org.example.daos.ReviewDao;
import org.example.models.Review;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin
public class ReviewController {

    private final ReviewDao reviewDao;

    public ReviewController(ReviewDao reviewDao) {
        this.reviewDao = reviewDao;
    }

    @GetMapping
    public List<Review> getReviews(
            Principal principal,
            Authentication authentication,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String cuisine,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        String username = principal != null ? principal.getName() : null;
        boolean isAdmin = hasAdminRole(authentication);
        return reviewDao.getVisibleReviews(username, isAdmin, keyword, cuisine, sortBy, sortDir);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Review createReview(@RequestBody Review review, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in required.");
        }
        if (review.getRestaurantName() == null || review.getRestaurantName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant name is required.");
        }
        review.setOwnerUsername(principal.getName());
        return reviewDao.createReview(review);
    }

    @PutMapping("/{id}")
    public Review updateReview(@PathVariable int id, @RequestBody Review updated, Principal principal, Authentication authentication) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in required.");
        }
        Review existing = reviewDao.getReviewById(id);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found.");
        }
        if (!existing.getOwnerUsername().equals(principal.getName()) && !hasAdminRole(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot edit another user's review.");
        }
        return reviewDao.updateReview(id, updated);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@PathVariable int id, Principal principal, Authentication authentication) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in required.");
        }
        Review existing = reviewDao.getReviewById(id);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found.");
        }
        if (!existing.getOwnerUsername().equals(principal.getName()) && !hasAdminRole(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete another user's review.");
        }
        reviewDao.deleteReview(id);
    }

    private boolean hasAdminRole(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}