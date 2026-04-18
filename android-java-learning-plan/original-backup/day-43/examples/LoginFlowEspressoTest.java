package com.example.day43;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.IdlingRegistry;
import androidx.test.espresso.idling.CountingIdlingResource;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.news.LoginActivity;
import com.example.news.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

/**
 * Espresso UI 测试示例：验证登录流程。
 *
 * 设计要点：
 * 1. 使用 CountingIdlingResource 包裹异步网络请求，避免 Thread.sleep。
 * 2. 在 setUp 中注册 IdlingResource，在 tearDown 中注销，防止资源泄漏。
 * 3. 输入用户名密码后点击登录，验证 RecyclerView 是否正常展示。
 */
@RunWith(AndroidJUnit4.class)
public class LoginFlowEspressoTest {

    private static final String IDLING_RES_NAME = "login_network_call";
    private CountingIdlingResource idlingResource;

    @Before
    public void setUp() {
        ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class);
        scenario.onActivity(activity -> {
            // 生产环境中建议通过测试专用的 Factory 或 Dagger TestComponent 暴露该资源
            idlingResource = activity.getLoginIdlingResource();
        });
        IdlingRegistry.getInstance().register(idlingResource);
    }

    @After
    public void tearDown() {
        if (idlingResource != null) {
            IdlingRegistry.getInstance().unregister(idlingResource);
        }
    }

    @Test
    public void login_withValidCredentials_showsArticleList() {
        onView(withId(R.id.etUsername))
                .perform(typeText("alice"), closeSoftKeyboard());
        onView(withId(R.id.etPassword))
                .perform(typeText("secret123"), closeSoftKeyboard());
        onView(withId(R.id.btnLogin))
                .perform(click());

        // 由于 CountingIdlingResource 会阻塞 Espresso 直到网络请求完成，
        // 此处无需 Thread.sleep，断言是安全且稳定的。
        onView(withId(R.id.rvArticles))
                .check(matches(isDisplayed()));
    }
}
