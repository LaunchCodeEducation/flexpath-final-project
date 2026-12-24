package org.example.daos;

import org.example.models.DiaryCollection;
import org.example.models.Review;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Component
public class CollectionDao {

    private final JdbcTemplate jdbcTemplate;

    public CollectionDao(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    public List<DiaryCollection> getCollections(String currentUsername, boolean isAdmin, String nameQuery, String ownerQuery, String sortBy, String sortDir) {
        StringBuilder sql = new StringBuilder(
            "SELECT id, name, description, owner_username, is_public FROM collections WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if (!isAdmin) {
            if (currentUsername != null) {
                sql.append("AND (is_public = TRUE OR owner_username = ?) ");
                params.add(currentUsername);
            } else {
                sql.append("AND is_public = TRUE ");
            }
        }

        if (nameQuery != null && !nameQuery.isBlank()) {
            sql.append("AND name LIKE ? ");
            params.add("%" + nameQuery.trim() + "%");
        }

        if (ownerQuery != null && !ownerQuery.isBlank()) {
            sql.append("AND owner_username LIKE ? ");
            params.add("%" + ownerQuery.trim() + "%");
        }

        String safeSort = "owner_username".equals(sortBy) ? "owner_username"
                : ("name".equals(sortBy) ? "name" : "id");
        String safeDir = "DESC".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        sql.append("ORDER BY ").append(safeSort).append(" ").append(safeDir);

        List<DiaryCollection> collections = jdbcTemplate.query(sql.toString(), new CollectionRowMapper(), params.toArray());
        for (DiaryCollection col : collections) {
            col.setReviews(getFilteredReviewsForCollection(col.getId(), currentUsername, isAdmin));
        }
        return collections;
    }

    public DiaryCollection getCollectionById(int id, String currentUsername, boolean isAdmin) {
        String sql = "SELECT id, name, description, owner_username, is_public FROM collections WHERE id = ?";
        List<DiaryCollection> list = jdbcTemplate.query(sql, new CollectionRowMapper(), id);
        if (list.isEmpty()) return null;

        DiaryCollection col = list.get(0);
        if (!col.isPublic() && !isAdmin && (currentUsername == null || !col.getOwnerUsername().equals(currentUsername))) {
            return null;
        }
        col.setReviews(getFilteredReviewsForCollection(id, currentUsername, isAdmin));
        return col;
    }

    private List<Review> getFilteredReviewsForCollection(int collectionId, String currentUsername, boolean isAdmin) {
        StringBuilder sql = new StringBuilder(
            "SELECT r.id, r.restaurant_name, r.city, r.rating, r.cuisine, r.review_text, r.owner_username, r.is_public " +
            "FROM reviews r " +
            "JOIN collection_reviews cr ON r.id = cr.review_id " +
            "WHERE cr.collection_id = ? "
        );
        List<Object> params = new ArrayList<>();
        params.add(collectionId);

        if (!isAdmin) {
            if (currentUsername != null) {
                sql.append("AND (r.is_public = TRUE OR r.owner_username = ?) ");
                params.add(currentUsername);
            } else {
                sql.append("AND r.is_public = TRUE ");
            }
        }
        return jdbcTemplate.query(sql.toString(), new ReviewDao.ReviewRowMapper(), params.toArray());
    }

    public DiaryCollection createCollection(DiaryCollection col) {
        String sql = "INSERT INTO collections (name, description, owner_username, is_public) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, col.getName());
            ps.setString(2, col.getDescription());
            ps.setString(3, col.getOwnerUsername());
            ps.setBoolean(4, col.isPublic());
            return ps;
        }, keyHolder);
        int newId = keyHolder.getKey().intValue();
        return getCollectionById(newId, col.getOwnerUsername(), false);
    }

    public void updateCollection(int id, DiaryCollection col) {
        jdbcTemplate.update(
            "UPDATE collections SET name = ?, description = ?, is_public = ? WHERE id = ?",
            col.getName(), col.getDescription(), col.isPublic(), id
        );
    }

    public void deleteCollection(int id) {
        jdbcTemplate.update("DELETE FROM collections WHERE id = ?", id);
    }

    public void addReviewToCollection(int collectionId, int reviewId) {
        jdbcTemplate.update(
            "INSERT IGNORE INTO collection_reviews (collection_id, review_id) VALUES (?, ?)",
            collectionId, reviewId
        );
    }

    public void removeReviewFromCollection(int collectionId, int reviewId) {
        jdbcTemplate.update(
            "DELETE FROM collection_reviews WHERE collection_id = ? AND review_id = ?",
            collectionId, reviewId
        );
    }

    private static class CollectionRowMapper implements RowMapper<DiaryCollection> {
        @Override
        public DiaryCollection mapRow(ResultSet rs, int rowNum) throws SQLException {
            DiaryCollection col = new DiaryCollection();
            col.setId(rs.getInt("id"));
            col.setName(rs.getString("name"));
            col.setDescription(rs.getString("description"));
            col.setOwnerUsername(rs.getString("owner_username"));
            col.setPublic(rs.getBoolean("is_public"));
            return col;
        }
    }
}