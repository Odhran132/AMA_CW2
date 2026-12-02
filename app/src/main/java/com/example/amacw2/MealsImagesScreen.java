package com.example.amacw2;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;

import androidx.annotation.NonNull;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.example.amacw2.data.MealEntity;

import org.json.JSONException;

import java.util.ArrayList;

public class MealsImagesScreen extends AppCompatActivity
{

    private static final String TAG = "MealsImagesScreen";                                          //Logcat and volley tag for search request
    private static final String KEY_RESULTS = "results";
    private static final String KEY_SELECTED = "selected";
    private static final String KEY_STATUS = "status";
    private static final String KEY_LOADING = "loading";

    private EditText searchInput;
    private Button searchBtn;
    private TextView statusTxt;
    private ListView titlesList;
    private ImageView mealImg;

    private RequestQueue queue;                                                                     //Volley queue (handles JSON and iamage requests

    private ArrayList<MealEntity> results = new ArrayList<>();                                      //the meals behind the list rows
    private ArrayAdapter<String> adapter;                                                           //connects the titles to the ListView
    private int selectedIndex = -1;                                                                 //which row is tapped
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meals_images_screen);

        searchInput = findViewById(R.id.titleSearchInput);                                          //connecting the XML fields to the java variables
        searchBtn = findViewById(R.id.titleSearchBtn);
        statusTxt = findViewById(R.id.imagesStatusTxt);
        titlesList = findViewById(R.id.mealTitlesList);
        mealImg = findViewById(R.id.selectedMealImg);

        LinearLayout container = findViewById(R.id.resultsContainer);                               //landscape layout
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE)   //if the orientation is landscape
        {
            container.setOrientation(LinearLayout.HORIZONTAL);                                      //fields get set side to side

            titlesList.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));                   //the list takes half the width with full height

            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(                  //container: width = 0, height = MATCH_PARENT, weight = 1f (float)
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            imageParams.setMarginStart((int) (8 * getResources().getDisplayMetrics().density));     //adds gap to left side of image so wont touch, dp gets turned into pixels (8 * density)
            mealImg.setLayoutParams(imageParams);                                                   //applies imageParams
        }

        queue = Volley.newRequestQueue(this);                                                //create Volley queue

        adapter = new ArrayAdapter<>(this, R.layout.item_meal_title, new ArrayList<>());     //adapter - uses item_meal_title.xml as the look of each row

        titlesList.setAdapter(adapter);                                                             //attaching adapter to the ListView

        titlesList.setOnItemClickListener((parent, view, position, id) -> selectMeal(position));    //tapping a row loads its meal image, position = which row (0-4)
        searchBtn.setOnClickListener(v -> searchMeals());
        findViewById(R.id.imagesBackBtn).setOnClickListener(v -> finish());

        searchInput.setOnEditorActionListener((v, actionId, event) ->                               //keyboard search key also searches
        {
            if (actionId == EditorInfo.IME_ACTION_SEARCH)
            {
                searchMeals();
                return true;
            }
            return false;
        });

        if (savedInstanceState != null)                                                             //(Task 5)after rotation - restore the list, the selected meal and image, and the message
        {
            statusTxt.setText(savedInstanceState.getString(KEY_STATUS, ""));

            @SuppressWarnings("unchecked")                                                          //get the saved list of meals back (hides warning for this variable only)
            ArrayList<MealEntity> saved =
                    (ArrayList<MealEntity>) savedInstanceState.getSerializable(KEY_RESULTS);        //retrieving state before rotation

            if (saved != null)
            {
                showResults(saved);                                                                 //refill the ListView
                int selected = savedInstanceState.getInt(KEY_SELECTED, -1);
                if (selected >= 0 && selected < results.size())                                     //a valid row was selected
                {
                    selectMeal(selected);                                                           //re-highlight it and reload its image
                }
            }

            if (savedInstanceState.getBoolean(KEY_LOADING))                                         //a search was in progress during rotation - run again
            {
                searchMeals();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState)                                    //save state before rotation
    {
        super.onSaveInstanceState(outState);
        outState.putSerializable(KEY_RESULTS, results);                                             //ArrayList + MealEntity are both Serializable
        outState.putInt(KEY_SELECTED, selectedIndex);
        outState.putString(KEY_STATUS, statusTxt.getText().toString());
        outState.putBoolean(KEY_LOADING, loading);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState)                       //runs after onStart, once the EditText has its text back
    {
        super.onRestoreInstanceState(savedInstanceState);
        if (savedInstanceState.getBoolean(KEY_LOADING))                                             //a search was running when rotated - run it again
        {
            searchMeals();
        }
    }

    @Override
    protected void onStop()                                                                         //leaving or rotating = cancel pending search and image requests
    {
        super.onStop();
        queue.cancelAll(TAG);
        queue.cancelAll(TAG + "_image");
    }

    private void searchMeals()                                                                      //validate - request - take first 5 - show titles (Task 4)
    {
        hideKeyboard();                                                                             //ensure results are not behind the keyboard
        String input = searchInput.getText().toString();

        String error = MealApi.validateInput(input, "part of a meal title");
        if (error != null)
        {
            searchInput.setError(error);
            statusTxt.setText(error);
            showResults(new ArrayList<>());                                                         //empty the list
            return;
        }

        String query = input.trim();
        showResults(new ArrayList<>());                                                             //clear old results first
        setLoading(true);
        statusTxt.setText(R.string.searching);

        StringRequest request = new StringRequest(Request.Method.GET, MealApi.buildSearchUrl(query), //same as task 2 - "search.php?s=" already returns meals whose title CONTAINS the text
                response ->                                                                         //success
                {
                    setLoading(false);
                    try
                    {
                        int total = MealApi.countMeals(response);                                   //how many the API found
                        ArrayList<MealEntity> firstFive =                                           //only the first 5, in API order
                                MealApi.parseFirstMeals(response, MealApi.MAX_RESULTS);
                        Log.d(TAG, "\"" + query + "\": API returned " + total
                                + ", showing " + firstFive.size());

                        if (firstFive.isEmpty())                                                    //API returned no meals
                        {
                            statusTxt.setText("No meals found with \"" + query + "\" in the title.");
                        }
                        else if (total > MealApi.MAX_RESULTS)                                       //more than 5 - state we are only showing 5
                        {
                            statusTxt.setText("Showing the first " + MealApi.MAX_RESULTS + " of "
                                    + total + " matching meals. "
                                    + getString(R.string.tap_title_hint) + ".");
                        }
                        else                                                                        //1-5 results
                        {
                            statusTxt.setText(total + " matching meal(s). "
                                    + getString(R.string.tap_title_hint) + ".");
                        }
                        showResults(firstFive);                                                     //put titles in ListView
                    }
                    catch (JSONException e)
                    {
                        Log.e(TAG, "Bad JSON", e);
                        statusTxt.setText("The server sent data the app couldn't read.");
                    }
                },
                volleyError ->                                                                      //failure
                {
                    setLoading(false);
                    Log.e(TAG, "Volley error", volleyError);
                    statusTxt.setText(MealApi.describeError(volleyError));
                });

        request.setTag(TAG);
        queue.add(request);
    }

    private void showResults(ArrayList<MealEntity> meals)                                           //replaces the list contents these meals (empty list = clear)
    {
        results = meals;                                                                            //keep full meal objects (for image URLS)
        selectedIndex = -1;                                                                         //nothing selected yet
        adapter.clear();                                                                            //remove old titles
        adapter.addAll(MealApi.namesOf(meals));                                                     //add new titles
        adapter.notifyDataSetChanged();                                                             //tell ListView to redraw
        titlesList.clearChoices();                                                                  //remove old highlight
        mealImg.setImageDrawable(null);                                                             //remove old image
    }


    private void selectMeal(int position)                                                           //meal tapped - highlight it and download its image
    {
        selectedIndex = position;                                                                   //remembers for rotation
        titlesList.setItemChecked(position, true);                                            //highlight the row
        MealEntity meal = results.get(position);                                                    //row index = index in results list

        String url = meal.getMealThumb();                                                           //the image URL from the JSON
        if (url == null)
        {
            mealImg.setImageResource(android.R.drawable.ic_menu_report_image);                      //show placeholder icon
            return;
        }

        queue.cancelAll(TAG + "_image");                                                        //if end user clicks between titles - cancel prior image download

        ImageRequest imageRequest = new ImageRequest(url,                                           //Volley image request
                (Bitmap bitmap) -> mealImg.setImageBitmap(bitmap),                                  //success - show it
                0, 0,                                                                     //no size limit
                ImageView.ScaleType.FIT_CENTER,
                Bitmap.Config.RGB_565,                                                              //colour format
                error ->                                                                            //failure
                {
                    Log.e(TAG, "Image failed for " + meal.getMealName(), error);
                    mealImg.setImageResource(android.R.drawable.ic_menu_report_image);
                    statusTxt.setText("Couldn't load the image: " + MealApi.describeError(error));
                });

        imageRequest.setTag(TAG + "_image");                                                        //seperate tag so it can be cancelled on its own
        queue.add(imageRequest);
    }

    private void setLoading(boolean isLoading)                                                      //track loading state - disables search while waiting
    {
        loading = isLoading;
        searchBtn.setEnabled(!isLoading);
    }

    private void hideKeyboard()                                                                     //hides the on screen keyboard
    {
        View focused = getCurrentFocus();                                                           //the view the keyboard is typing into
        if (focused != null)
        {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);                          //hide it
            focused.clearFocus();
        }
    }
}