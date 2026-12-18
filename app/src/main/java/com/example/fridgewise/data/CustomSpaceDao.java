package com.example.fridgewise.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.example.fridgewise.model.CustomSpace;
import com.example.fridgewise.model.CustomSpaceItem;
import java.util.List;

@Dao
public interface CustomSpaceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertSpace(CustomSpace space);

    @Update
    void updateSpace(CustomSpace space);

    @Delete
    void deleteSpace(CustomSpace space);

    @Query("SELECT * FROM custom_spaces")
    LiveData<List<CustomSpace>> getAllSpaces();

    @Query("SELECT * FROM custom_spaces WHERE isHidden = 0 AND isArchived = 0")
    LiveData<List<CustomSpace>> getVisibleSpaces();

    @Query("SELECT * FROM custom_spaces WHERE isHidden = 1 AND isArchived = 0")
    LiveData<List<CustomSpace>> getHiddenSpaces();

    @Query("SELECT * FROM custom_spaces WHERE isArchived = 1")
    LiveData<List<CustomSpace>> getArchivedSpaces();

    @Query("SELECT * FROM custom_spaces")
    List<CustomSpace> getAllSpacesSync();

    @Query("SELECT * FROM custom_spaces WHERE chamberId = :chamberId")
    List<CustomSpace> getSectionsForChamberSync(int chamberId);

    @Query("SELECT * FROM custom_spaces WHERE id = :id")
    LiveData<CustomSpace> getSpaceById(int id);

    @Query("SELECT * FROM custom_spaces WHERE id = :id")
    CustomSpace getSpaceByIdSync(int id);

    @Query("DELETE FROM custom_spaces")
    void deleteAllSpaces();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertItem(CustomSpaceItem item);

    @Update
    void updateItem(CustomSpaceItem item);

    @Delete
    void deleteItem(CustomSpaceItem item);

    @Query("SELECT * FROM custom_space_items WHERE spaceId = :spaceId")
    LiveData<List<CustomSpaceItem>> getItemsForSpace(int spaceId);

    @Query("SELECT * FROM custom_space_items WHERE spaceId = :spaceId")
    List<CustomSpaceItem> getItemsForSpaceSync(int spaceId);

    @Query("SELECT * FROM custom_space_items")
    List<CustomSpaceItem> getAllCustomSpaceItemsSync();

    @Query("DELETE FROM custom_space_items")
    void deleteAllItems();

    @Query("SELECT COUNT(*) FROM custom_space_items WHERE spaceId = :spaceId")
    int getItemCountForSpace(int spaceId);

    @Query("SELECT DISTINCT name FROM custom_space_items WHERE name LIKE '%' || :query || '%' LIMIT 10")
    List<String> searchCustomSpaceItemNames(String query);

    @Query("SELECT DISTINCT name FROM custom_space_items ORDER BY id DESC LIMIT 10")
    List<String> getRecentCustomSpaceItemNames();

    @Query("SELECT * FROM custom_space_items WHERE name = :name ORDER BY id DESC LIMIT 1")
    CustomSpaceItem getLastCustomSpaceItemByName(String name);

    @Query("DELETE FROM custom_space_items WHERE id IN (:ids)")
    void deleteItemsByIdsChunked(List<Integer> ids);

    default void deleteItemsByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return;
        int batchSize = 500;
        int size = ids.size();
        for (int i = 0; i < size; i += batchSize) {
            int end = Math.min(size, i + batchSize);
            List<Integer> batch = ids.subList(i, end);
            deleteItemsByIdsChunked(batch);
        }
    }
}
