package com.example.amacw2;

import androidx.appcompat.app.AppCompatActivity;

import android.view.View;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import com.example.amacw2.data.MealDao;
import com.example.amacw2.data.MealDatabase;

public class MainActivity extends AppCompatActivity
{
    View mealByNameBtn, mealSearchBtn, mealsImagesBtn;
    private static final String TAG = "MainActivity";                                               //Tag used to filter this screens messages in Logcat

    private MealDao mealDao;                                                                        //database access
    private TextView savedMealsTxt;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mealDao = MealDatabase.getInstance(getApplicationContext()).mealDao();                      //get the shared database and its DAO
        savedMealsTxt = findViewById(R.id.savedMealsTxt);                                           //linking xml fields to the java variables


        mealByNameBtn = findViewById(R.id.mealByNameBtn);
        mealByNameBtn.setOnClickListener(v ->                                                       //navigates end user to task 2 screen
        {
            Intent intent = new Intent(MainActivity.this, MealByNameScreen.class);
            startActivity(intent);
        });


        mealSearchBtn = findViewById(R.id.sMealSearchBtn);
        mealSearchBtn.setOnClickListener(v ->                                                       //navigates end user to task 3 screen
        {
            Intent intent = new Intent(MainActivity.this, SavedMealsScreen.class);
            startActivity(intent);
        });


        mealsImagesBtn = findViewById(R.id.bMealsImagesBtn);
        mealsImagesBtn.setOnClickListener(v ->                                                      ////navigates end user to task 4 screen
        {
            Intent intent = new Intent(MainActivity.this, MealsImagesScreen.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume()                                                                       //ensures the count updates after you save a meal
    {                                                                                               //Runs everytime this screen comes back into view
        super.onResume();
        refreshSavedMealsCount();
    }

    private void refreshSavedMealsCount()                                                           //Seeds the database (if needed) and updates the count
    {                                                                                               //Database mustn't run on the main/UI thread, so it runs on the worker thread
        new Thread(() ->
        {
            int inserted = MealDatabase.seedInitialMeals(mealDao);                                  //inserts 2 spec meals, then returns 2 on first launch
            Log.d(TAG, "Seeding: " + inserted + " new meal(s) inserted");

            int count = mealDao.getMealCount();                                                     //how many meals are saved now

            runOnUiThread(() ->
                    savedMealsTxt.setText(getString(R.string.saved_meals_count, count)));
        }).start();
    }

}