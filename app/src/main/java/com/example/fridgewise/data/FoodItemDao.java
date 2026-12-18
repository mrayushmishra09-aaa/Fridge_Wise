package com.example.fridgewise.data;

import androidx.room.Dao;
import androidx.room.Update;
import androidx.room.Insert;
import androidx.room.Delete;
import androidx.room.Query;
import androidx.room.OnConflictStrategy;
import com.example.fridgewise.model.FoodItem;
import java.util.List;

@Dao
public interface FoodItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(FoodItem item);

    @Update
    void update(FoodItem item);

    @Delete
    void delete(FoodItem item);

    @Query("SELECT * FROM food_items ORDER BY expiryTimestamp ASC")
    List<FoodItem> getAllItems();

    @Query("SELECT * FROM food_items WHERE id = :id")
    FoodItem getItemById(int id);

    @Query("SELECT DISTINCT name FROM food_items WHERE name LIKE '%' || :query || '%' LIMIT 10")
    List<String> searchItemNames(String query);

    @Query("SELECT DISTINCT name FROM food_items ORDER BY id DESC LIMIT 10")
    List<String> getRecentItemNames();

    @Query("SELECT * FROM food_items WHERE name = :name ORDER BY id DESC LIMIT 1")
    FoodItem getLastItemByName(String name);

    @Query("DELETE FROM food_items")
    void deleteAll();
}
