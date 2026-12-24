package org.example.daos;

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
import java.util.Set;

@Component
public class ReviewDao {

    private final JdbcTemplate jdbcTemplate;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("restaurant_name", "rating", "city", "id");

    public ReviewDao(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    public List<Review> getVisibleReviews(String currentUsername, boolean isAdmin, String keyword, String cuisine, String sortBy, String sortDir) {
        StringBuilder sql = new StringBuilder(
            "SELECT id, restaurant_name, city, rating, cuisine, review_text, owner_username, is_public " +
            "FROM reviews WHERE 1=1 "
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

        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (restaurant_name LIKE ? OR review_text LIKE ? OR city LIKE ?) ");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if (cuisine != null && !cuisine.isBlank()) {
            sql.append("AND cuisine LIKE ? ");
            params.add("%" + cuisine.trim() + "%");
        }

        String safeSort = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "id";
        String safeDir = "DESC".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        sql.append("ORDER BY ").append(safeSort).append(" ").append(safeDir);

        return jdbcTemplate.query(sql.toString(), new ReviewRowMapper(), params.toArray());
    }

    public Review getReviewById(int id) {
        String sql = "SELECT id, restaurant_name, city, rating, cuisine, review_text, owner_username, is_public FROM reviews WHERE id = ?";
        List<Review> list = jdbcTemplate.query(sql, new ReviewRowMapper(), id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Review createReview(Review review) {
        String sql = "INSERT INTO reviews (restaurant_name, city, rating, cuisine, review_text, owner_username, is_public) VALUES (?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, review.getRestaurantName());
            ps.setString(2, review.getCity());
            if (review.getRating() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, review.getRating());
            }
            ps.setString(4, review.getCuisine());
            ps.setString(5, review.getReviewText());
            ps.setString(6, review.getOwnerUsername());
            ps.setBoolean(7, review.isPublic());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        return key != null ? getReviewById(key.intValue()) : null;
    }

    public Review updateReview(int id, Review review) {
        String sql = "UPDATE reviews SET restaurant_name = ?, city = ?, rating = ?, cuisine = ?, review_text = ?, is_public = ? WHERE id = ?";
        jdbcTemplate.update(sql,
                review.getRestaurantName(),
                review.getCity(),
                review.getRating(),
                review.getCuisine(),
                review.getReviewText(),
                review.isPublic(),
                id);
        return getReviewById(id);
    }

    public boolean deleteReview(int id) {
        return jdbcTemplate.update("DELETE FROM reviews WHERE id = ?", id) > 0;
    }

    public static class ReviewRowMapper implements RowMapper<Review> {
        @Override
        public Review mapRow(ResultSet rs, int rowNum) throws SQLException {
            Review review = new Review();
            review.setId(rs.getInt("id"));
            review.setRestaurantName(rs.getString("restaurant_name"));
            review.setCity(rs.getString("city"));

            int ratingVal = rs.getInt("rating");
            review.setRating(rs.wasNull() ? null : ratingVal);

            review.setCuisine(rs.getString("cuisine"));
            review.setReviewText(rs.getString("review_text"));
            review.setOwnerUsername(rs.getString("owner_username"));
            review.setPublic(rs.getBoolean("is_public"));
            return review;
        }
    }
}