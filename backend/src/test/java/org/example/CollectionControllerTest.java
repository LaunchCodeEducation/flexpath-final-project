package org.example;

import org.example.controllers.CollectionController;
import org.example.daos.CollectionDao;
import org.example.daos.ReviewDao;
import org.example.models.DiaryCollection;
import org.example.models.Review;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionControllerTest {
    private CollectionDao collectionDao;
    private ReviewDao reviewDao;
    private CollectionController controller;

    @BeforeEach
    void setUp() {
        collectionDao = mock(CollectionDao.class);
        reviewDao = mock(ReviewDao.class);
        controller = new CollectionController(collectionDao, reviewDao);
    }

    @Test
    void ownerCanEditCollection() {
        var alice = signedInAs("alice", "USER");
        DiaryCollection existing = collection("Austin Favorites", "alice");
        DiaryCollection updated = collection("Austin BBQ Favorites", "alice");

        when(collectionDao.getCollectionById(1, "alice", false))
                .thenReturn(existing, updated);

        DiaryCollection result = controller.updateCollection(1, updated, alice, alice);

        assertEquals("Austin BBQ Favorites", result.getName());
        verify(collectionDao).updateCollection(1, updated);
    }

    @Test
    void anotherRegularUserCannotEditCollection() {
        var bob = signedInAs("bob", "USER");
        DiaryCollection existing = collection("Austin Favorites", "alice");
        DiaryCollection updated = collection("New Name", "bob");

        when(collectionDao.getCollectionById(1, "bob", false)).thenReturn(existing);

        var error = assertThrows(ResponseStatusException.class,
                () -> controller.updateCollection(1, updated, bob, bob));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(collectionDao, never()).updateCollection(anyInt(), any(DiaryCollection.class));
    }

    @Test
    void adminCanEditAnotherUsersCollection() {
        var admin = signedInAs("admin", "ADMIN");
        DiaryCollection existing = collection("Austin Favorites", "alice");
        DiaryCollection updated = collection("Austin BBQ Favorites", "alice");

        when(collectionDao.getCollectionById(1, "admin", true))
                .thenReturn(existing, updated);

        DiaryCollection result = controller.updateCollection(1, updated, admin, admin);

        assertEquals("Austin BBQ Favorites", result.getName());
        verify(collectionDao).updateCollection(1, updated);
    }

    @Test
    void creatingCollectionUsesSignedInUsernameAsOwner() {
        var alice = signedInAs("alice", "USER");
        DiaryCollection input = collection("Austin Favorites", "someone-else");

        when(collectionDao.createCollection(input)).thenReturn(input);

        DiaryCollection result = controller.createCollection(input, alice);

        assertEquals("alice", result.getOwnerUsername());
        verify(collectionDao).createCollection(input);
    }

    @Test
    void blankCollectionNameIsRejected() {
        var alice = signedInAs("alice", "USER");
        DiaryCollection input = collection("   ", "alice");

        var error = assertThrows(ResponseStatusException.class,
                () -> controller.createCollection(input, alice));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(collectionDao, never()).createCollection(any(DiaryCollection.class));
    }

    @Test
    void ownerCanAddPublicReviewToCollection() {
        var alice = signedInAs("alice", "USER");
        Review review = new Review();
        review.setPublic(true);
        review.setOwnerUsername("bob");

        when(collectionDao.getCollectionById(1, "alice", false))
                .thenReturn(collection("Austin Favorites", "alice"));
        when(reviewDao.getReviewById(2)).thenReturn(review);

        controller.addReview(1, 2, alice, alice);

        verify(collectionDao).addReviewToCollection(1, 2);
    }

    @Test
    void ownerCannotAddAnotherUsersPrivateReview() {
        var alice = signedInAs("alice", "USER");
        Review review = new Review();
        review.setPublic(false);
        review.setOwnerUsername("bob");

        when(collectionDao.getCollectionById(1, "alice", false))
                .thenReturn(collection("Austin Favorites", "alice"));
        when(reviewDao.getReviewById(2)).thenReturn(review);

        var error = assertThrows(ResponseStatusException.class,
                () -> controller.addReview(1, 2, alice, alice));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(collectionDao, never()).addReviewToCollection(anyInt(), anyInt());
    }

    @Test
    void ownerCanRemoveReviewFromCollection() {
        var alice = signedInAs("alice", "USER");

        when(collectionDao.getCollectionById(1, "alice", false))
                .thenReturn(collection("Austin Favorites", "alice"));

        controller.removeReview(1, 2, alice, alice);

        verify(collectionDao).removeReviewFromCollection(1, 2);
    }

    private DiaryCollection collection(String name, String owner) {
        DiaryCollection collection = new DiaryCollection();
        collection.setName(name);
        collection.setOwnerUsername(owner);
        return collection;
    }

    private UsernamePasswordAuthenticationToken signedInAs(String username, String role) {
        return new UsernamePasswordAuthenticationToken(
                username, null, List.of(new SimpleGrantedAuthority(role)));
    }
}