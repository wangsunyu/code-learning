# Day 21 评分标准与参考答案

## 评分维度（满分 100 分 + 扩展 10 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 城市列表、天气详情、设置页、底部导航是否全部实现 |
| 页面跳转 | 25% | Fragment 切换、Activity 跳转、Intent 传值是否正确 |
| 代码结构 | 20% | 类的划分是否合理，数据模型是否清晰 |
| 界面设计 | 15% | 布局是否整洁，信息展示是否清晰 |
| 扩展加分 | +10 | 搜索功能、收藏功能 |

---

## 参考答案

### WeatherData.java

```java
public class WeatherData implements Serializable {
    private String city;
    private int temperature;
    private String condition;
    private String wind;

    public WeatherData(String city, int temperature, String condition, String wind) {
        this.city = city;
        this.temperature = temperature;
        this.condition = condition;
        this.wind = wind;
    }

    public String getCity() { return city; }
    public int getTemperature() { return temperature; }
    public String getCondition() { return condition; }
    public String getWind() { return wind; }
}
```

### CityListFragment.java

```java
public class CityListFragment extends Fragment {
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_city_list, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ListView listView = view.findViewById(R.id.list_view);
        List<WeatherData> dataList = getWeatherData();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
            android.R.layout.simple_list_item_1,
            getCityNames(dataList));
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, v, position, id) -> {
            WeatherData data = dataList.get(position);
            Intent intent = new Intent(requireContext(), WeatherDetailActivity.class);
            intent.putExtra("weather", data);
            startActivity(intent);
        });
    }

    private List<WeatherData> getWeatherData() {
        return Arrays.asList(
            new WeatherData("北京", 22, "晴", "北风3级"),
            new WeatherData("上海", 25, "多云", "东南风2级"),
            new WeatherData("广州", 28, "雨", "南风4级"),
            new WeatherData("深圳", 27, "多云", "东风3级"),
            new WeatherData("杭州", 24, "晴", "北风2级"),
            new WeatherData("成都", 20, "阴", "西风1级")
        );
    }

    private List<String> getCityNames(List<WeatherData> list) {
        List<String> names = new ArrayList<>();
        for (WeatherData data : list) {
            names.add(data.getCity() + " - " + data.getTemperature() + "°C");
        }
        return names;
    }
}
```

### WeatherDetailActivity.java

```java
public class WeatherDetailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weather_detail);

        WeatherData data = (WeatherData) getIntent().getSerializableExtra("weather");

        if (data != null) {
            ((TextView) findViewById(R.id.tv_city)).setText(data.getCity());
            ((TextView) findViewById(R.id.tv_temp)).setText(data.getTemperature() + "°C");
            ((TextView) findViewById(R.id.tv_condition)).setText(data.getCondition());
            ((TextView) findViewById(R.id.tv_wind)).setText(data.getWind());
        }

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }
}
```

---

## 常见错误提醒

1. **自定义对象没有实现 Serializable**：Intent 传递自定义对象时需要实现 Serializable 或 Parcelable。
2. **Fragment 中直接用 `getActivity()` 跳转到 Activity**：可以，但要判空。
3. **ListView 没有设置 Adapter**：会显示空白。
4. **BottomNavigationView 的菜单项没有和 Fragment 对应**：切换逻辑写错。
5. **返回按钮用了 `startActivity`**：应该用 `finish()` 结束当前 Activity。
