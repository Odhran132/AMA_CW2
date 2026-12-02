package com.example.amacw2;


import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import com.example.amacw2.data.MealEntity;

import org.junit.Test;

import java.util.List;

// LOCAL UNIT TESTS - run on the computer's JVM, no emulator needed
// They test MealApi's validation and JSON parsing using fake JSON,
// so they don't need the internet`.
public class MealApiTest
{
    private static String meal(String name, String tags)                                            //builds the JSON for one fake meal
    {
        return "{\"strMeal\":\"" + name + "\",\"strCategory\":\"Pasta\",\"strArea\":\"Italian\","
                + "\"strMealThumb\":\"https://example.com/" + name.replace(" ", "") + ".jpg\","
                + "\"strTags\":" + (tags == null ? "null" : "\"" + tags + "\"") + ","
                + "\"strYoutube\":\"https://www.youtube.com/watch?v=abc\","
                + "\"strIngredient1\":\"penne rigate\",\"strIngredient2\":\"olive oil\","
                + "\"strIngredient3\":\"garlic\",\"strIngredient4\":\"chopped tomatoes\"}";
    }

    private static String response(String... meals)                                                 //wraps meals in {"meals":[ ... ]} like a real API response
    {
        return "{\"meals\":[" + String.join(",", meals) + "]}";
    }

    private static final String NO_RESULTS = "{\"meals\":null}";                                    //what the API returns when no results are found

    @Test
    public void emptyInput_isRejected()                                                             //test - empty, spaces-only and null input all give an error
    {
        assertNotNull(MealApi.validateInput("", "a meal name"));
        assertNotNull(MealApi.validateInput("    ", "a meal name"));
        assertNotNull(MealApi.validateInput(null, "a meal name"));
    }

    @Test
    public void invalidCharacters_areRejected()                                                     //test - symbols outside the allowed pattern give an error
    {
        assertNotNull(MealApi.validateInput("@@@", "a meal name"));
        assertNotNull(MealApi.validateInput("%", "a meal name"));
        assertNotNull(MealApi.validateInput("pie_", "a meal name"));
    }

    @Test
    public void normalMealNames_areAccepted()                                                       //test - real meal names (with spaces, &, ') are accepted - whereas null = no error
    {
        assertNull(MealApi.validateInput("Arrabiata", "a meal name"));
        assertNull(MealApi.validateInput("  Sweet and Sour Pork ", "a meal name"));
        assertNull(MealApi.validateInput("Beef & Mustard Pie", "a meal name"));
        assertNull(MealApi.validateInput("Shepherd's Pie", "a meal name"));
    }

    @Test
    public void exactMatch_ignoresCaseAndOuterWhitespace()                                          //test - matching ignores case + outer spaces but a partial name is NOT a match
    {
        assertTrue(MealApi.isExactMatch("Spicy Arrabiata Penne", "  spicy ARRABIATA penne  "));
        assertFalse(MealApi.isExactMatch("Spicy Arrabiata Penne", "Arrabiata"));
    }

    @Test
    public void findExactMatch_picksTheExactMealFromSeveral() throws Exception                      //test - from 2 results, the exact one ("Arrabiata") is picked and its fields parsed
    {                                                                                               //       a JSON null tag becomes a Java null
        String json = response(meal("Spicy Arrabiata Penne", "Pasta,Curry"), meal("Arrabiata", null));
        MealEntity found = MealApi.findExactMatch(json, " arrabiata ");
        assertNotNull(found);
        assertEquals("Arrabiata", found.getMealName());
        assertEquals("Pasta", found.getCategory());
        assertEquals("penne rigate", found.getIngredient1());
        assertNull("JSON null tags must become Java null, not \"null\"", found.getTags());
    }

    @Test
    public void findExactMatch_returnsNullWhenOnlyPartialMatches() throws Exception                 //test - only a partial match exists = null ("not found" message shown)
    {
        String json = response(meal("Spicy Arrabiata Penne", null));
        assertNull(MealApi.findExactMatch(json, "Arrabiata"));
    }

    @Test
    public void findExactMatch_returnsNullWhenApiFindsNothing() throws Exception                    //test - API found nothing ({"meals":null}) = null, no crash
    {
        assertNull(MealApi.findExactMatch(NO_RESULTS, "NotARealMeal"));
    }

    @Test
    public void parseFirstMeals_limitsToFiveInApiOrder() throws Exception                           //test - 7 results means only 5 kept, first is A and fifth is E (API order kept) - total still 7
    {
        String json = response(meal("A", null), meal("B", null), meal("C", null),
                meal("D", null), meal("E", null), meal("F", null), meal("G", null));

        List<MealEntity> meals = MealApi.parseFirstMeals(json, MealApi.MAX_RESULTS);

        assertEquals(5, meals.size());
        assertEquals("A", meals.get(0).getMealName());
        assertEquals("E", meals.get(4).getMealName());
        assertEquals(7, MealApi.countMeals(json));
    }

    @Test
    public void parseFirstMeals_returnsAllWhenFewerThanFive() throws Exception                      //test - fewer than 5 results = all of them returned
    {
        String json = response(meal("A", null), meal("B", null));
        assertEquals(2, MealApi.parseFirstMeals(json, MealApi.MAX_RESULTS).size());
    }

    @Test
    public void parseFirstMeals_emptyListWhenNoResults() throws Exception                           //test - no results -> empty list and count 0
    {
        assertTrue(MealApi.parseFirstMeals(NO_RESULTS, MealApi.MAX_RESULTS).isEmpty());
        assertEquals(0, MealApi.countMeals(NO_RESULTS));
    }

    @Test
    public void searchUrl_isEncoded()                                                               //test - input is trimmed and spaces are encoded as + in the URL
    {
        assertEquals(MealApi.SEARCH_URL + "Sweet+and+Sour+Pork",
                MealApi.buildSearchUrl("  Sweet and Sour Pork "));
    }
}
