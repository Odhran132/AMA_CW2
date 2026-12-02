package com.example.amacw2.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

// INSTRUMENTATION TESTS - they test the DAO: duplicate prevention (Task 1) and the substring search (Task 3).
@RunWith(AndroidJUnit4.class)
public class MealDaoTest
{
    private MealDatabase db;
    private MealDao dao;

    @Before
    public void createDb()                                                                          //ensures for EVERY test: create a brand new, empty database in memory
    {                                                                                               //ensure the tests don't affect each other or the real apps data
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, MealDatabase.class)
                .allowMainThreadQueries()
                .build();
        dao = db.mealDao();
    }

    @After
    public void closeDb()                                                                           //after every test - close the database
    {
        db.close();
    }

    @Test
    public void seedingTwice_doesNotCreateDuplicates()                                              //test - 1st seed inserts 2, 2nd seed inserts 0, table still has 2
    {                                                                                               // = no duplicates on restart
        assertEquals(2, MealDatabase.seedInitialMeals(dao));
        assertEquals(0, MealDatabase.seedInitialMeals(dao));
        assertEquals(2, dao.getMealCount());
    }

    @Test
    public void savingSameApiMealTwice_isIgnored()                                                  //test - saving the same API meal twice = 1st gives a row id (>0), 2nd gives -1, only 1 row
    {
        MealEntity m = new MealEntity("Arrabiata", "Vegetarian", "Italian", null, null, null,
                "penne", "olive oil", "garlic", "tomatoes");
        assertTrue(dao.insertMeal(m) > 0);
        assertEquals(-1, dao.insertMeal(m));
        assertEquals(1, dao.getMealCount());
    }

    @Test
    public void search_matchesIngredientSubstring_caseInsensitive()                                 //test - "pEp" (mixed case) finds the meal with "red pepper" as an ingredient
    {                                                                                               //the specs example
        MealDatabase.seedInitialMeals(dao);
        dao.insertMeal(new MealEntity("Pepper Steak", "Beef", "American", null, null, null,
                "Beef", "red pepper", "Onion", "Salt"));

        List<MealEntity> results = dao.searchByNameOrIngredient("pEp");
        assertEquals(1, results.size());
        assertEquals("Pepper Steak", results.get(0).getMealName());
    }

    @Test
    public void search_matchesMealNameSubstring()                                                   //test - "MARENGO" (upper case) finds "Chicken Marengo" by its name
    {
        MealDatabase.seedInitialMeals(dao);
        List<MealEntity> results = dao.searchByNameOrIngredient("MARENGO");
        assertEquals(1, results.size());
        assertEquals("Chicken Marengo", results.get(0).getMealName());
    }

    @Test
    public void search_eachMatchingMealReturnedOnce()                                               //test - a meal is returned only once even if the term could match more than one column
    {                                                                                               //("chicken" is in Chicken Marengo's name AND its ingredient "Chicken Legs")
        MealDatabase.seedInitialMeals(dao);
        assertEquals(1, dao.searchByNameOrIngredient("salt").size());
        assertEquals(1, dao.searchByNameOrIngredient("chicken").size());
    }

    @Test
    public void search_noMatch_returnsEmptyList()                                                   //test - nothing matches "zzzz" = empty list
    {
        MealDatabase.seedInitialMeals(dao);
        assertTrue(dao.searchByNameOrIngredient("zzzz").isEmpty());
    }
}

