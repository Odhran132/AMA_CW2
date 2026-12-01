package com.example.amacw2.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao                                                                                                //Dao is the list of database operations the app is allowed to do
public interface MealDao
{
    @Insert(onConflict = OnConflictStrategy.IGNORE)                                                 //Inserts one meal (IGNORE for existing meal already there with same name
    long insertMeal(MealEntity meal);

    @Query("SELECT COUNT(*) FROM Meal")                                                             //Count the rows in the meal table (for being shown on main screen
    int getMealCount();

    @Query("SELECT * FROM Meal ORDER BY mealName")                                                  //Get every saved meal in alphabetical order
    List<MealEntity> getAllMeals();

    @Query("SELECT * FROM Meal WHERE mealName LIKE '%' || :term || '%' "                            //the case-insensitive search on the name or any of the ingredients (Task 3)
            + "OR ingredient1 LIKE '%' || :term || '%' "
            + "OR ingredient2 LIKE '%' || :term || '%' "
            + "OR ingredient3 LIKE '%' || :term || '%' "
            + "OR ingredient4 LIKE '%' || :term || '%' "
            + "ORDER BY mealName")
    List<MealEntity> searchByNameOrIngredient(String term);


}
