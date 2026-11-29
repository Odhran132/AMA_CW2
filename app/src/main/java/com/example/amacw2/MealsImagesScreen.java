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

    private static final String TAG = "MealsImagesScreen";
    private static final String KEY_RESULTS = "results";
    private static final String KEY_SELECTED = "selected";
    private static final String KEY_STATUS = "status";
    private static final String KEY_LOADING = "loading";

    private EditText searchInput;
    private Button searchBtn;
    private TextView statusTxt;
    private ListView titlesList;
    private ImageView mealImg;

    private RequestQueue queue;

    private ArrayList<MealEntity> results = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private int selectedIndex = -1;
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meals_images_screen);

        searchInput = findViewById(R.id.titleSearchInput);
        searchBtn = findViewById(R.id.titleSearchBtn);
        statusTxt = findViewById(R.id.imagesStatusTxt);
        titlesList = findViewById(R.id.mealTitlesList);
        mealImg = findViewById(R.id.selectedMealImg);

        LinearLayout container = findViewById(R.id.resultsContainer);
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE)
        {
            container.setOrientation(LinearLayout.HORIZONTAL);

            titlesList.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            imageParams.setMarginStart((int) (8 * getResources().getDisplayMetrics().density));
            mealImg.setLayoutParams(imageParams);
        }

        queue = Volley.newRequestQueue(this);                                          // ★ restored

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_activated_1,  // ★ restored
                new ArrayList<>());
        titlesList.setAdapter(adapter);                                                // ★ restored

        titlesList.setOnItemClickListener((parent, view, position, id) -> selectMeal(position));
        searchBtn.setOnClickListener(v -> searchMeals());
        findViewById(R.id.imagesBackBtn).setOnClickListener(v -> finish());

        searchInput.setOnEditorActionListener((v, actionId, event) ->
        {
            if (actionId == EditorInfo.IME_ACTION_SEARCH)
            {
                searchMeals();
                return true;
            }
            return false;
        });

        if (savedInstanceState != null)
        {
            statusTxt.setText(savedInstanceState.getString(KEY_STATUS, ""));

            @SuppressWarnings("unchecked")
            ArrayList<MealEntity> saved =
                    (ArrayList<MealEntity>) savedInstanceState.getSerializable(KEY_RESULTS);

            if (saved != null)
            {
                showResults(saved);
                int selected = savedInstanceState.getInt(KEY_SELECTED, -1);
                if (selected >= 0 && selected < results.size())
                {
                    selectMeal(selected);
                }
            }

            if (savedInstanceState.getBoolean(KEY_LOADING))
            {
                searchMeals();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState)
    {
        super.onSaveInstanceState(outState);
        outState.putSerializable(KEY_RESULTS, results);
        outState.putInt(KEY_SELECTED, selectedIndex);
        outState.putString(KEY_STATUS, statusTxt.getText().toString());
        outState.putBoolean(KEY_LOADING, loading);
    }

    @Override
    protected void onStop()
    {
        super.onStop();
        queue.cancelAll(TAG);
        queue.cancelAll(TAG + "_image");
    }

    private void searchMeals()
    {
        hideKeyboard();
        String input = searchInput.getText().toString();

        String error = MealApi.validateInput(input, "part of a meal title");
        if (error != null)
        {
            searchInput.setError(error);
            statusTxt.setText(error);
            showResults(new ArrayList<>());
            return;
        }

        String query = input.trim();
        showResults(new ArrayList<>());
        setLoading(true);
        statusTxt.setText(R.string.searching);

        StringRequest request = new StringRequest(Request.Method.GET, MealApi.buildSearchUrl(query),
                response ->
                {
                    setLoading(false);
                    try
                    {
                        int total = MealApi.countMeals(response);
                        ArrayList<MealEntity> firstFive =
                                MealApi.parseFirstMeals(response, MealApi.MAX_RESULTS);
                        Log.d(TAG, "\"" + query + "\": API returned " + total
                                + ", showing " + firstFive.size());

                        if (firstFive.isEmpty())
                        {
                            statusTxt.setText("No meals found with \"" + query + "\" in the title.");
                        }
                        else if (total > MealApi.MAX_RESULTS)
                        {
                            statusTxt.setText("Showing the first " + MealApi.MAX_RESULTS + " of "
                                    + total + " matching meals. "
                                    + getString(R.string.tap_title_hint) + ".");
                        }
                        else
                        {
                            statusTxt.setText(total + " matching meal(s). "
                                    + getString(R.string.tap_title_hint) + ".");
                        }
                        showResults(firstFive);
                    }
                    catch (JSONException e)
                    {
                        Log.e(TAG, "Bad JSON", e);
                        statusTxt.setText("The server sent data the app couldn't read.");
                    }
                },
                volleyError ->
                {
                    setLoading(false);
                    Log.e(TAG, "Volley error", volleyError);
                    statusTxt.setText(MealApi.describeError(volleyError));
                });

        request.setTag(TAG);
        queue.add(request);
    }

    private void showResults(ArrayList<MealEntity> meals)
    {
        results = meals;
        selectedIndex = -1;
        adapter.clear();
        adapter.addAll(MealApi.namesOf(meals));
        adapter.notifyDataSetChanged();
        titlesList.clearChoices();
        mealImg.setImageDrawable(null);
    }


    private void selectMeal(int position)
    {
        selectedIndex = position;
        titlesList.setItemChecked(position, true);
        MealEntity meal = results.get(position);

        String url = meal.getMealThumb();
        if (url == null)
        {
            mealImg.setImageResource(android.R.drawable.ic_menu_report_image);
            return;
        }

        queue.cancelAll(TAG + "_image");

        ImageRequest imageRequest = new ImageRequest(url,
                (Bitmap bitmap) -> mealImg.setImageBitmap(bitmap),
                0, 0, ImageView.ScaleType.FIT_CENTER, Bitmap.Config.RGB_565,
                error ->
                {
                    Log.e(TAG, "Image failed for " + meal.getMealName(), error);
                    mealImg.setImageResource(android.R.drawable.ic_menu_report_image);
                    statusTxt.setText("Couldn't load the image: " + MealApi.describeError(error));
                });

        imageRequest.setTag(TAG + "_image");
        queue.add(imageRequest);
    }

    private void setLoading(boolean isLoading)
    {
        loading = isLoading;
        searchBtn.setEnabled(!isLoading);
    }

    private void hideKeyboard()
    {
        View focused = getCurrentFocus();
        if (focused != null)
        {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
            focused.clearFocus();
        }
    }
}