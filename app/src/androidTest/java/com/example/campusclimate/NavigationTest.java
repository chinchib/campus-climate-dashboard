package com.example.campusclimate;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class NavigationTest {

    @Rule
    public ActivityScenarioRule<MainActivity> rule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void dashboard_to_history_and_back() {
        // 1. we start on the dashboard
        onView(withId(R.id.btnHistory)).check(matches(isDisplayed()));

        // 2. tap "Historique"
        onView(withId(R.id.btnHistory)).perform(click());

        // 3. the history screen is shown (toolbar title + live chart)
        onView(withText("Historique")).check(matches(isDisplayed()));
        onView(withId(R.id.chartLive)).check(matches(isDisplayed()));

        // 4. the back arrow returns to the dashboard
        onView(withContentDescription("Retour")).perform(click());
        onView(withId(R.id.btnHistory)).check(matches(isDisplayed()));
    }
}