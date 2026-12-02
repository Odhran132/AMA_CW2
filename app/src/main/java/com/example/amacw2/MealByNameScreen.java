package com.example.amacw2;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import androidx.annotation.NonNull;

import android.graphics.Bitmap;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.example.amacw2.data.MealDao;
import com.example.amacw2.data.MealDatabase;
import com.example.amacw2.data.MealEntity;

import org.json.JSONException;
public class MealByNameScreen extends AppCompatActivity
{

    private static final String TAG = "MealByNameScreen";                                           //Logcat tag, also used as the volley request tag

    private static final String KEY_MEAL = "current_meal";                                          //Keys for saving state in the bundle on rotation
    private static final String KEY_STATUS = "status";
    private static final String KEY_LOADING = "loading";

    private EditText mealNameInput;
    private Button searchBtn;
    private Button saveBtn;
    private TextView statusTxt;
    private TextView detailsTxt;
    private ImageView mealImg;

    private RequestQueue queue;                                                                     //volley queue, sends requests in the background
    private MealDao mealDao;                                                                        //database access

    private MealEntity currentMeal;
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_by_name_screen);

        mealNameInput = findViewById(R.id.mealNameInput);                                           //linking XML fields with java variables
        searchBtn = findViewById(R.id.searchNameBtn);
        saveBtn = findViewById(R.id.saveMealBtn);
        statusTxt = findViewById(R.id.nameStatusTxt);
        detailsTxt = findViewById(R.id.nameMealDetailsTxt);
        mealImg = findViewById(R.id.nameMealImg);

        queue = Volley.newRequestQueue(this);                                                //create the volley queue
        mealDao = MealDatabase.getInstance(getApplicationContext()).mealDao();                      //get the DAO


        searchBtn.setOnClickListener(v -> searchMeal());
        saveBtn.setOnClickListener(v -> saveMeal());
        findViewById(R.id.nameBackBtn).setOnClickListener(v -> finish());

        mealNameInput.setOnEditorActionListener((v, actionId, event) ->                             //pressing the keyboards search key also runs the search
        {
            if (actionId == EditorInfo.IME_ACTION_SEARCH)
            {
                searchMeal();
                return true;
            }
            return false;
        });

        if (savedInstanceState != null)                                                             //savedInstanceState is NOT null when the activity is being recreated after roation
        {                                                                                           //restore what was on the screen before (Task 5, state persists across rotation)
            statusTxt.setText(savedInstanceState.getString(KEY_STATUS, ""));

            MealEntity saved = (MealEntity) savedInstanceState.getSerializable(KEY_MEAL);           //restore the meal object (due to MealEntity being Serializable)
            if (saved != null)
            {
                showMeal(saved);                                                                    //redraw details, images and save button
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState)                                    //store the screens state in the bundle (called before the activity is destroyed from the rotation
    {
        super.onSaveInstanceState(outState);
        outState.putSerializable(KEY_MEAL, currentMeal);
        outState.putString(KEY_STATUS, statusTxt.getText().toString());
        outState.putBoolean(KEY_LOADING, loading);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState)                       //runs after onStart, once the EditText has its text back
    {
        super.onRestoreInstanceState(savedInstanceState);
        if (savedInstanceState.getBoolean(KEY_LOADING))                                             //a search was running when rotated - run it again
        {
            searchMeal();
        }
    }

    @Override
    protected void onStop()                                                                         //cancels this screens pending requests if the screen is no longer visible (rotating)
    {
        super.onStop();
        queue.cancelAll(TAG);
    }

    private void searchMeal()                                                                       //Task 2's search of validate, build URL, send the StringRequest, check the exact match then show
    {
        String input = mealNameInput.getText().toString();                                          //what the user typed

        String error = MealApi.validateInput(input, "a meal name");                           //validation, null means ok then anything else throws the error message
        if (error != null)
        {
            mealNameInput.setError(error);                                                          //red error on the input
            clearMeal();                                                                            //remove any old result
            statusTxt.setText(error);                                                               //show message too
            return;                                                                                 //stops, doesn't call the API
        }

        String query = input.trim();                                                                //remove leading/trailing spaces
        clearMeal();                                                                                //clears previous result
        setLoading(true);                                                                           //disables search button whilst waiting
        statusTxt.setText(R.string.searching);

        String url = MealApi.buildSearchUrl(query);                                                 //full encoded URL
        Log.d(TAG, "Requesting " + url);                                                       //visible in Logcat

        StringRequest request = new StringRequest(Request.Method.GET, url,                          // Volley does the network call on a background thread and runs these callbacks on the UI thread.
                response ->
                {
                    setLoading(false);
                    try
                    {
                        MealEntity meal = MealApi.findExactMatch(response, query);                  //look through all returned meals for an exact name search
                        if (meal == null)
                        {
                            statusTxt.setText("No meal called \"" + query + "\" was found. "
                                    + "Check the spelling and enter the full meal name.");
                        }
                        else                                                                        //branch runs when a meal is found
                        {
                            statusTxt.setText("Meal found:");
                            showMeal(meal);
                        }
                    }
                    catch (JSONException e)                                                         // response wasn't valid JSON
                    {
                        Log.e(TAG, "Bad JSON", e);
                        statusTxt.setText("The server sent data the app couldn't read.");
                    }
                },
                volleyError ->                                                                      //volley failure: no internet, timeout (etc)
                {
                    setLoading(false);
                    Log.e(TAG, "Volley error", volleyError);
                    statusTxt.setText(MealApi.describeError(volleyError));
                });

        request.setTag(TAG);
        queue.add(request);
    }


    private void showMeal(MealEntity meal)                                                          //puts a meal on screen
    {
        currentMeal = meal;
        detailsTxt.setText(meal.toDisplayString());
        saveBtn.setVisibility(View.VISIBLE);
        saveBtn.setEnabled(true);
        loadImage(meal.getMealThumb());
    }

    private void clearMeal()                                                                        //removes any meal from the screen
    {
        currentMeal = null;
        detailsTxt.setText("");
        saveBtn.setVisibility(View.GONE);
        mealImg.setImageDrawable(null);
        mealImg.setVisibility(View.GONE);
    }

    private void loadImage(String url)                                                              //Downloads the meal image with a volley ImageRequest
    {
        if (url == null)                                                                            //meal has no image
        {
            mealImg.setVisibility(View.GONE);
            return;
        }
        mealImg.setVisibility(View.VISIBLE);

        ImageRequest imageRequest = new ImageRequest(url,                                           //ImageRequest (url, success listener, maxwidth (etc))
                (Bitmap bitmap) -> mealImg.setImageBitmap(bitmap),
                0, 0, ImageView.ScaleType.CENTER_CROP, Bitmap.Config.RGB_565,
                error ->
                {
                    Log.e(TAG, "Image failed", error);
                    mealImg.setImageResource(android.R.drawable.ic_menu_report_image);
                });
        imageRequest.setTag(TAG);
        queue.add(imageRequest);
    }


    private void saveMeal()                                                                         //save the shown meal into Room (Task 2 part 4)
    {
        if (currentMeal == null) return;                                                            //nothing to save
        MealEntity toSave = currentMeal;                                                            //local copy for the thread to use
        saveBtn.setEnabled(false);                                                                  //stops double taps

        new Thread(() ->
        {
            long rowId = mealDao.insertMeal(toSave);                                                //-1 if a meal with this same name already exists
            runOnUiThread(() ->                                                                     //back to UI thread to show a Toast
            {
                if (rowId == -1)
                {
                    Toast.makeText(this, toSave.getMealName() + " is already saved",
                            Toast.LENGTH_SHORT).show();
                }
                else
                {
                    Toast.makeText(this, toSave.getMealName() + " saved to the database",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void setLoading(boolean isLoading)                                                      //tracks whether a search is in progress and disables search while it is
    {
        loading = isLoading;
        searchBtn.setEnabled(!isLoading);
    }
}