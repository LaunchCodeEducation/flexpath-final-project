package org.example.daos;

import org.example.models.Review;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReviewDaoTest {
    private ReviewDao dao;
    private Connection connection;
    private PreparedStatement statement;
    private ResultSet rows;

    @BeforeEach
    void setUp() throws SQLException {
        DataSource dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        rows = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);

        dao = new ReviewDao(dataSource);
    }

    @Test
    void guestQueryRequestsOnlyPublicReviewsAndMapsBlankRating() throws SQLException {
        when(rows.next()).thenReturn(true, false);
        when(rows.getInt("id")).thenReturn(2);
        when(rows.getString("restaurant_name")).thenReturn("Bluebonnet Smokehouse & BBQ");
        when(rows.getString("city")).thenReturn("Austin, TX");
        when(rows.getString("owner_username")).thenReturn("alice");
        when(rows.getBoolean("is_public")).thenReturn(true);
        when(rows.wasNull()).thenReturn(true);

        List<Review> reviews = dao.getVisibleReviews(
                null, false, null, null, "restaurant_name", "ASC");

        assertEquals(1, reviews.size());
        Review review = reviews.get(0);
        assertEquals(2, review.getId());
        assertEquals("Bluebonnet Smokehouse & BBQ", review.getRestaurantName());
        assertEquals("Austin, TX", review.getCity());
        assertEquals("alice", review.getOwnerUsername());
        assertTrue(review.isPublic());
        assertNull(review.getRating());
        assertTrue(capturedSql().contains("AND is_public = TRUE"));
    }

    @Test
    void signedInQueryIncludesOwnReviewsAndBindsFilters() throws SQLException {
        dao.getVisibleReviews("alice", false, " brisket ", " BBQ ", "rating", "desc");

        String sql = capturedSql();
        assertTrue(sql.contains("is_public = TRUE OR owner_username = ?"));
        assertTrue(sql.contains("restaurant_name LIKE ?"));
        assertTrue(sql.contains("cuisine LIKE ?"));
        assertTrue(sql.endsWith("ORDER BY rating DESC"));

        verify(statement).setString(1, "alice");
        verify(statement).setString(2, "%brisket%");
        verify(statement).setString(3, "%brisket%");
        verify(statement).setString(4, "%brisket%");
        verify(statement).setString(5, "%BBQ%");
    }

    @Test
    void adminQueryOmitsVisibilityFilterAndUsesDefaultSortForUnknownField() throws SQLException {
        dao.getVisibleReviews("admin", true, null, null, "unknown", null);

        String sql = capturedSql();
        assertFalse(sql.contains("AND is_public = TRUE"));
        assertFalse(sql.contains("owner_username = ?"));
        assertTrue(sql.endsWith("ORDER BY id ASC"));
    }

    private String capturedSql() throws SQLException {
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        return sql.getValue();
    }
}