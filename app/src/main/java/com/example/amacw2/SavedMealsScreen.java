package com.example.amacw2;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import androidx.annotation.NonNull;
import android.util.Log;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.example.amacw2.data.MealDao;
import com.example.amacw2.data.MealDatabase;
import com.example.amacw2.data.MealEntity;

import java.util.List;

public class SavedMealsScreen extends AppCompatActivity
{

    private static final String TAG = "SavedMealsScreen";                                           //Logcat tag
    private static final String KEY_STATUS = "status";                                              //bundle keys for rotation
    private static final String KEY_RESULTS = "results";

    private EditText searchInput;
    private TextView statusTxt;
    private TextView resultsTxt;
    private MealDao mealDao;                                                                        //database access

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_meals_screen);

        searchInput = findViewById(R.id.savedSearchInput);                                          //linking xml fields to java variables
        statusTxt = findViewById(R.id.savedStatusTxt);
        resultsTxt = findViewById(R.id.savedResultsTxt);
        Button searchBtn = findViewById(R.id.savedSearchBtn);

        mealDao = MealDatabase.getInstance(getApplicationContext()).mealDao();                      //get the DAO

        searchBtn.setOnClickListener(v -> searchSavedMeals());
        findViewById(R.id.savedBackBtn).setOnClickListener(v -> finish());

        searchInput.setOnEditorActionListener((v, actionId, event) ->                               //ensuring the keyboard search also triggers the search
        {
            if (actionId == EditorInfo.IME_ACTION_SEARCH)
            {
                searchSavedMeals();
                return true;
            }
            return false;
        });

        if (savedInstanceState != null)                                                             //after rotation, put the previous message and results back (Task 5)
        {
            statusTxt.setText(savedInstanceState.getString(KEY_STATUS, ""));
            resultsTxt.setText(savedInstanceState.getString(KEY_RESULTS, ""));
        }

    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState)                                    //before rotation destroys the screen save the message and results text
    {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_STATUS, statusTxt.getText().toString());
        outState.putString(KEY_RESULTS, resultsTxt.getText().toString());
    }

    private void searchSavedMeals()                                                                 //validate, query Room on a background thread and then show all matches
    {
        String input = searchInput.getText().toString();

        String error = MealApi.validateInput(input, "part of a meal or ingredient name");      //same validation as the other screens
        if (error != null)
        {
            searchInput.setError(error);
            statusTxt.setText(error);
            resultsTxt.setText("");
            return;
        }

        String term = input.trim();
        statusTxt.setText(R.string.searching);

        new Thread(() ->                                                                            //room can't run on the main thread -> worker thread
        {
            List<MealEntity> matches = mealDao.searchByNameOrIngredient(term);                      //the LIKE '%term%' query in MealDao, matches name or any ingredient
            Log.d(TAG, "\"" + term + "\" matched " + matches.size() + " meal(s)");

            StringBuilder sb = new StringBuilder();                                                 //builds one big text block- each meal's full details, with a divider between meals
            for (int i = 0; i < matches.size(); i++)
            {
                if (i > 0) sb.append("\n\n────────────\n\n");                                       //divider before every meal except the first
                sb.append(matches.get(i).toDisplayString());
            }

            runOnUiThread(() ->                                                                     //back to the UI thread to update the views
            {
                if (matches.isEmpty())
                {
                    statusTxt.setText("No saved meals contain \"" + term
                            + "\" in their name or ingredients.");
                }
                else
                {
                    statusTxt.setText(matches.size() + " saved meal(s) match \"" + term + "\":");
                }
                resultsTxt.setText(sb.toString());
            });
        }).start();
    }


}