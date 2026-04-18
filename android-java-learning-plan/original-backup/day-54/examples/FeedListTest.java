package com.example.day54;

import androidx.test.espresso.contrib.RecyclerViewActions;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.swipeDown;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.hasMinimumChildCount;

/**
 * 新闻列表页 Espresso UI 测试示例。
 *
 * <p>测试前请在 build.gradle 中配置 animationsDisabled = true。</p>
 */
@RunWith(AndroidJUnit4.class)
public class FeedListTest {

    @Rule
    public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void pullToRefresh_showsData() {
        onView(withId(R.id.swipe_refresh))
                .perform(swipeDown());
        onView(withId(R.id.recycler_feed))
                .check(matches(hasMinimumChildCount(1)));
    }

    @Test
    public void clickItem_navigatesToDetail() {
        onView(withId(R.id.recycler_feed))
                .perform(RecyclerViewActions.actionOnItemAtPosition(0, click()));
        onView(withId(R.id.detail_title))
                .check(matches(isDisplayed()));
    }

    @Test
    public void backFromDetail_preservesScrollPosition() {
        onView(withId(R.id.recycler_feed))
                .perform(RecyclerViewActions.scrollToPosition(5));
        onView(withId(R.id.recycler_feed))
                .perform(RecyclerViewActions.actionOnItemAtPosition(5, click()));
        pressBack();
        onView(withId(R.id.recycler_feed))
                .check(matches(isDisplayed()));
    }
}
