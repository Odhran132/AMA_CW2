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

@RunWith(AndroidJUnit4.class)
public class MealDaoTest
{
    private MealDatabase db;
    private MealDao dao;

    @Before
    public void createDb()
    {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, MealDatabase.class)
                .allowMainThreadQueries()
                .build();
        dao = db.mealDao();
    }

    @After
    public void closeDb()
    {
        db.close();
    }

    @Test
    public void seedingTwice_doesNotCreateDuplicates()
    {
        assertEquals(2, MealDatabase.seedInitialMeals(dao));
        assertEquals(0, MealDatabase.seedInitialMeals(dao));
        assertEquals(2, dao.getMealCount());
    }

    @Test
    public void savingSameApiMealTwice_isIgnored()
    {
        MealEntity m = new MealEntity("Arrabiata", "Vegetarian", "Italian", null, null, null,
                "penne", "olive oil", "garlic", "tomatoes");
        assertTrue(dao.insertMeal(m) > 0);
        assertEquals(-1, dao.insertMeal(m));
        assertEquals(1, dao.getMealCount());
    }

    @Test
    public void search_matchesIngredientSubstring_caseInsensitive()
    {
        MealDatabase.seedInitialMeals(dao);
        dao.insertMeal(new MealEntity("Pepper Steak", "Beef", "American", null, null, null,
                "Beef", "red pepper", "Onion", "Salt"));

        List<MealEntity> results = dao.searchByNameOrIngredient("pEp");
        assertEquals(1, results.size());
        assertEquals("Pepper Steak", results.get(0).getMealName());
    }

    @Test
    public void search_matchesMealNameSubstring()
    {
        MealDatabase.seedInitialMeals(dao);
        List<MealEntity> results = dao.searchByNameOrIngredient("MARENGO");
        assertEquals(1, results.size());
        assertEquals("Chicken Marengo", results.get(0).getMealName());
    }

    @Test
    public void search_eachMatchingMealReturnedOnce()
    {
        MealDatabase.seedInitialMeals(dao);
        assertEquals(1, dao.searchByNameOrIngredient("salt").size());
        assertEquals(1, dao.searchByNameOrIngredient("chicken").size());
    }

    @Test
    public void search_noMatch_returnsEmptyList()
    {
        MealDatabase.seedInitialMeals(dao);
        assertTrue(dao.searchByNameOrIngredient("zzzz").isEmpty());
    }
}

