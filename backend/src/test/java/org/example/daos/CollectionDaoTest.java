package org.example.daos;

import org.example.models.DiaryCollection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionDaoTest {
    private CollectionDao dao;
    private Connection connection;
    private PreparedStatement collectionStatement;
    private PreparedStatement memberStatement;
    private ResultSet collectionRows;
    private ResultSet memberRows;

    @BeforeEach
    void setUp() throws SQLException {
        DataSource dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        collectionStatement = mock(PreparedStatement.class);
        memberStatement = mock(PreparedStatement.class);
        collectionRows = mock(ResultSet.class);
        memberRows = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(collectionStatement);
        when(connection.prepareStatement(contains("JOIN collection_reviews")))
                .thenReturn(memberStatement);
        when(collectionStatement.executeQuery()).thenReturn(collectionRows);
        when(memberStatement.executeQuery()).thenReturn(memberRows);

        dao = new CollectionDao(dataSource);
    }

    @Test
    void guestListRequestsOnlyPublicCollectionsAndPublicMemberReviews() throws SQLException {
        stubCollectionRow(true);
        when(memberRows.next()).thenReturn(true, false);
        when(memberRows.getInt("id")).thenReturn(2);
        when(memberRows.getString("restaurant_name")).thenReturn("Pecan Street Smokehouse");
        when(memberRows.getBoolean("is_public")).thenReturn(true);

        var result = dao.getCollections(null, false, null, null, "name", "ASC");

        assertEquals(1, result.size());
        var collection = result.get(0);
        assertEquals(7, collection.getId());
        assertEquals("Austin Favorites", collection.getName());
        assertEquals("BBQ spots", collection.getDescription());
        assertEquals("alice", collection.getOwnerUsername());
        assertTrue(collection.isPublic());
        assertEquals(1, collection.getReviews().size());
        assertEquals("Pecan Street Smokehouse",
                collection.getReviews().get(0).getRestaurantName());

        verify(connection).prepareStatement(contains("AND is_public = TRUE"));
        verify(connection).prepareStatement(contains("AND r.is_public = TRUE"));
    }

    @Test
    void signedInListBindsNameAndOwnerFiltersAndSortsDescending() throws SQLException {
        dao.getCollections("alice", false, " Austin ", " ali ", "owner_username", "desc");

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());

        assertTrue(sql.getValue().contains("(is_public = TRUE OR owner_username = ?)"));
        assertTrue(sql.getValue().contains("name LIKE ?"));
        assertTrue(sql.getValue().contains("owner_username LIKE ?"));
        assertTrue(sql.getValue().endsWith("ORDER BY owner_username DESC"));
        verify(collectionStatement).setString(1, "alice");
        verify(collectionStatement).setString(2, "%Austin%");
        verify(collectionStatement).setString(3, "%ali%");
    }

    @Test
    void guestCannotReadPrivateCollection() throws SQLException {
        stubCollectionRow(false);

        assertNull(dao.getCollectionById(7, null, false));
        verify(memberStatement, never()).executeQuery();
    }

    @Test
    void ownerCanReadPrivateCollectionWithFilteredMembers() throws SQLException {
        stubCollectionRow(false);

        var result = dao.getCollectionById(7, "alice", false);

        assertNotNull(result);
        assertFalse(result.isPublic());
        verify(connection).prepareStatement(
                contains("(r.is_public = TRUE OR r.owner_username = ?)"));
        verify(memberStatement).setString(2, "alice");
    }

    @Test
    void adminCanReadAnotherUsersPrivateCollection() throws SQLException {
        stubCollectionRow(false);

        var result = dao.getCollectionById(7, "admin", true);

        assertNotNull(result);
        assertEquals("alice", result.getOwnerUsername());
        verify(memberStatement).executeQuery();
        verify(connection, never()).prepareStatement(contains("AND r.is_public = TRUE"));
        verify(connection, never()).prepareStatement(contains("AND (r.is_public = TRUE"));
    }

    @Test
    void missingCollectionReturnsNull() throws SQLException {
        assertNull(dao.getCollectionById(99, "alice", false));
        verify(memberStatement, never()).executeQuery();
    }

    @Test
    void createCollectionReadsBackTheGeneratedId() throws SQLException {
        PreparedStatement insert = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);
        ResultSetMetaData keyMetadata = mock(ResultSetMetaData.class);

        when(connection.prepareStatement(
                startsWith("INSERT INTO collections"), eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(insert);
        when(insert.executeUpdate()).thenReturn(1);
        when(insert.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true, false);
        when(keys.getMetaData()).thenReturn(keyMetadata);
        when(keyMetadata.getColumnCount()).thenReturn(1);
        when(keyMetadata.getColumnLabel(1)).thenReturn("id");
        when(keys.getObject(1)).thenReturn(7);
        stubCollectionRow(true);

        var result = dao.createCollection(sampleCollection());

        assertEquals(7, result.getId());
        assertEquals("Austin Favorites", result.getName());
        verify(insert).setString(1, "Austin Favorites");
        verify(insert).setString(2, "BBQ spots");
        verify(insert).setString(3, "alice");
        verify(insert).setBoolean(4, true);
        verify(collectionStatement).setObject(1, 7);
    }

    @Test
    void updateCollectionSavesNameDescriptionAndVisibility() throws SQLException {
        var updated = sampleCollection();
        updated.setName("Austin BBQ Favorites");
        updated.setPublic(false);

        dao.updateCollection(7, updated);

        verify(connection).prepareStatement(startsWith("UPDATE collections SET"));
        verify(collectionStatement).setString(1, "Austin BBQ Favorites");
        verify(collectionStatement).setString(2, "BBQ spots");
        verify(collectionStatement).setObject(3, false);
        verify(collectionStatement).setObject(4, 7);
        verify(collectionStatement).executeUpdate();
    }

    @Test
    void addReviewWritesCollectionAndReviewIds() throws SQLException {
        dao.addReviewToCollection(7, 2);

        verify(connection).prepareStatement(startsWith("INSERT IGNORE INTO collection_reviews"));
        verify(collectionStatement).setObject(1, 7);
        verify(collectionStatement).setObject(2, 2);
        verify(collectionStatement).executeUpdate();
    }

    @Test
    void removeReviewDeletesOnlyTheMembership() throws SQLException {
        dao.removeReviewFromCollection(7, 2);

        verify(connection).prepareStatement(
                "DELETE FROM collection_reviews WHERE collection_id = ? AND review_id = ?");
        verify(collectionStatement).setObject(1, 7);
        verify(collectionStatement).setObject(2, 2);
        verify(collectionStatement).executeUpdate();
    }

    @Test
    void deleteCollectionUsesTheRequestedId() throws SQLException {
        dao.deleteCollection(7);

        verify(connection).prepareStatement("DELETE FROM collections WHERE id = ?");
        verify(collectionStatement).setObject(1, 7);
        verify(collectionStatement).executeUpdate();
    }

    private void stubCollectionRow(boolean isPublic) throws SQLException {
        when(collectionRows.next()).thenReturn(true, false);
        when(collectionRows.getInt("id")).thenReturn(7);
        when(collectionRows.getString("name")).thenReturn("Austin Favorites");
        when(collectionRows.getString("description")).thenReturn("BBQ spots");
        when(collectionRows.getString("owner_username")).thenReturn("alice");
        when(collectionRows.getBoolean("is_public")).thenReturn(isPublic);
    }

    private DiaryCollection sampleCollection() {
        DiaryCollection collection = new DiaryCollection();
        collection.setName("Austin Favorites");
        collection.setDescription("BBQ spots");
        collection.setOwnerUsername("alice");
        collection.setPublic(true);
        return collection;
    }
}