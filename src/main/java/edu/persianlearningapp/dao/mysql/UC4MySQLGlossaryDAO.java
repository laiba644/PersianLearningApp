package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IUC4GlossaryDAO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UC4MySQLGlossaryDAO implements IUC4GlossaryDAO {

    private static final String SQL_FIND_BY_CHAPTER =
            "SELECT entry_id, chapter_id, persian_word, urdu_meaning "
            + "FROM glossary_entries "
            + "WHERE chapter_id = ? "
            + "ORDER BY entry_id";

    private static final String SQL_INSERT =
            "INSERT INTO glossary_entries (chapter_id, persian_word, urdu_meaning) "
            + "VALUES (?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE glossary_entries "
            + "SET persian_word = ?, urdu_meaning = ? "
            + "WHERE entry_id = ? AND chapter_id = ?";

    private static final String SQL_DELETE =
            "DELETE FROM glossary_entries "
            + "WHERE entry_id = ? AND chapter_id = ?";
    @Override
    public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId) {
        List<UC4GlossaryEntryDTO> results = new ArrayList<UC4GlossaryEntryDTO>();
        try {
            Connection conn = DatabaseConnection.open();
            try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_CHAPTER)) {
                ps.setInt(1, chapterId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        results.add(new UC4GlossaryEntryDTO(rs.getInt("entry_id"),
                                rs.getInt("chapter_id"),
                                rs.getString("persian_word"),
                                rs.getString("urdu_meaning")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to load glossary entries for chapter " + chapterId, e);
        }
        return results;
    }

    @Override
    public int insert(UC4GlossaryEntryDTO entry) {
        try {
            Connection conn = DatabaseConnection.open();
            try (PreparedStatement ps = conn.prepareStatement(
                    SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, entry.getChapterId());
                ps.setString(2, entry.getPersianWord());
                ps.setString(3, entry.getUrduMeaning());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
            throw new DataAccessException(
                    "Insert succeeded but no generated key was returned.", null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert glossary entry.", e);
        }
    }

    @Override
    public boolean update(UC4GlossaryEntryDTO entry) {
        try {
            Connection conn = DatabaseConnection.open();
            try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
                ps.setString(1, entry.getPersianWord());
                ps.setString(2, entry.getUrduMeaning());
                ps.setInt(3, entry.getId());
                ps.setInt(4, entry.getChapterId());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to update glossary entry id=" + entry.getId(), e);
        }
    }

    @Override
    public boolean delete(int chapterId, int entryId) {
        try {
            Connection conn = DatabaseConnection.open();
            try (PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {
                ps.setInt(1, entryId);
                ps.setInt(2, chapterId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to delete glossary entry id=" + entryId
                    + " from chapter " + chapterId, e);
        }
    }
}
