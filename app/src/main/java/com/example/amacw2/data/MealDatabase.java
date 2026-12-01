package com.example.amacw2.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
                                                                                                    //Database class being the main access point to the data
@Database(entities = {MealEntity.class}, version = 1, exportSchema = false)                         //Entities being the tables it contains / schema being false meaning not to a schema JSON file into the project
public abstract class MealDatabase extends RoomDatabase
{
    private static final String DB_NAME = "Meals";
    private static MealDatabase instance;                                                           //the single shared instance - static so every screen uses the same one

    public static synchronized MealDatabase getInstance(Context context)                            //Returns the one database instance, creation upon the first time its asked for
    {
        if (instance == null)                                                                       //first call only
        {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                            MealDatabase.class, DB_NAME)
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;                                                                            //every later call returns the existing instance
    }

    public abstract MealDao mealDao();                                                              //Abstract method with 0 arguments returning the DAO - Room generates the code for it

    public static int seedInitialMeals(MealDao dao)                                                 //inserts the 2 meals from the spec (task 1)
    {
        MealEntity sweetAndSourPork = new MealEntity(
                "Sweet and Sour Pork", "Pork", "Chinese",
                "https://www.themealdb.com/images/media/meals/1529442316.jpg",
                "Sweet",
                "https://www.youtube.com/watch?v=mdaBIhgEAMo",
                "Pork", "Egg", "Water", "Salt");

        MealEntity chickenMarengo = new MealEntity(
                "Chicken Marengo", "Chicken", "French",
                "https://www.themealdb.com/images/media/meals/qpxvuq1511798906.jpg",
                null,
                "https://www.youtube.com/watch?v=U33HYUr-0Fw",
                "Olive Oil", "Mushrooms", "Chicken Legs", "Passata");

        int inserted = 0;
        if (dao.insertMeal(sweetAndSourPork) != -1) inserted++;
        if (dao.insertMeal(chickenMarengo) != -1) inserted++;
        return inserted;                                                                            //logged within MainActivity
    }
}

