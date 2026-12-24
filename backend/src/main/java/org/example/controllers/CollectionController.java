package org.example.controllers;

import org.example.daos.CollectionDao;
import org.example.daos.ReviewDao;
import org.example.models.DiaryCollection;
import org.example.models.Review;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/collections")
@CrossOrigin
public class CollectionController {

    private final CollectionDao collectionDao;
    private final ReviewDao reviewDao;

    public CollectionController(CollectionDao collectionDao, ReviewDao reviewDao) {
        this.collectionDao = collectionDao;
        this.reviewDao = reviewDao;
    }

    @GetMapping
    public List<DiaryCollection> getCollections(
            Principal principal,
            Authentication auth,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String owner,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        String username = principal != null ? principal.getName() : null;
        return collectionDao.getCollections(username, isAdmin(auth), name, owner, sortBy, sortDir);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DiaryCollection createCollection(@RequestBody DiaryCollection col, Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (col.getName() == null || col.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Collection name is required.");
        }
        col.setOwnerUsername(principal.getName());
        return collectionDao.createCollection(col);
    }

    @PutMapping("/{id}")
    public DiaryCollection updateCollection(@PathVariable int id, @RequestBody DiaryCollection updated, Principal principal, Authentication auth) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        DiaryCollection existing = collectionDao.getCollectionById(id, principal.getName(), isAdmin(auth));
        if (existing == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!existing.getOwnerUsername().equals(principal.getName()) && !isAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        collectionDao.updateCollection(id, updated);
        return collectionDao.getCollectionById(id, principal.getName(), isAdmin(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCollection(@PathVariable int id, Principal principal, Authentication auth) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        DiaryCollection existing = collectionDao.getCollectionById(id, principal.getName(), isAdmin(auth));
        if (existing == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!existing.getOwnerUsername().equals(principal.getName()) && !isAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        collectionDao.deleteCollection(id);
    }

    @PostMapping("/{collectionId}/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addReview(@PathVariable int collectionId, @PathVariable int reviewId, Principal principal, Authentication auth) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        DiaryCollection col = collectionDao.getCollectionById(collectionId, principal.getName(), isAdmin(auth));
        if (col == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!col.getOwnerUsername().equals(principal.getName()) && !isAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Review review = reviewDao.getReviewById(reviewId);
        if (review == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!review.isPublic() && !review.getOwnerUsername().equals(principal.getName()) && !isAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot add another user's private review.");
        }
        collectionDao.addReviewToCollection(collectionId, reviewId);
    }

    @DeleteMapping("/{collectionId}/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeReview(@PathVariable int collectionId, @PathVariable int reviewId, Principal principal, Authentication auth) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        DiaryCollection col = collectionDao.getCollectionById(collectionId, principal.getName(), isAdmin(auth));
        if (col == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!col.getOwnerUsername().equals(principal.getName()) && !isAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        collectionDao.removeReviewFromCollection(collectionId, reviewId);
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}
