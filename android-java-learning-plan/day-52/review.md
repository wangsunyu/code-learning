# Day 52（项目实战 Day 3）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 习惯列表展示 | 25% | RecyclerView + CardView + 颜色/图标展示 |
| 打卡功能 | 25% | 点击切换 completed 状态，UI 即时反馈 |
| 删除功能 | 15% | 长按弹出确认对话框，确认后删除 |
| 添加习惯 | 20% | 名称输入 + 颜色选择 + 保存 |
| Adapter 设计 | 15% | ViewHolder + 点击回调接口 |

---

## HabitAdapter.java 参考答案

```java
public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.HabitHolder> {
    private List<Habit> habits = new ArrayList<>();
    private OnHabitClickListener clickListener;
    private OnHabitLongClickListener longClickListener;

    public interface OnHabitClickListener {
        void onHabitClick(Habit habit);
    }

    public interface OnHabitLongClickListener {
        void onHabitLongClick(Habit habit);
    }

    public HabitAdapter(OnHabitClickListener clickListener,
                        OnHabitLongClickListener longClickListener) {
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public HabitHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_habit, parent, false);
        return new HabitHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HabitHolder holder, int position) {
        Habit habit = habits.get(position);
        holder.tvName.setText(habit.name);
        holder.tvIcon.setText(habit.icon.substring(0, 1).toUpperCase());
        holder.cardView.setCardBackgroundColor(habit.color);

        // 打卡状态由 Fragment 通过 LiveData 观察后更新，Adapter 只负责展示

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onHabitClick(habit);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onHabitLongClick(habit);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return habits.size();
    }

    public void setHabits(List<Habit> habits) {
        this.habits = habits;
        notifyDataSetChanged();
    }

    static class HabitHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvIcon;
        CardView cardView;

        HabitHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            tvIcon = itemView.findViewById(R.id.tv_icon);
            cardView = itemView.findViewById(R.id.card_view);
        }
    }
}
```

## item_habit.xml 参考答案

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView 
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/card_view"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="8dp"
    app:cardCornerRadius="12dp"
    app:cardElevation="4dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:padding="16dp"
        android:gravity="center_vertical">

        <TextView
            android:id="@+id/tv_icon"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:background="@drawable/circle_background"
            android:gravity="center"
            android:textColor="@android:color/white"
            android:textSize="20sp"
            android:textStyle="bold" />

        <TextView
            android:id="@+id/tv_name"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginStart="16dp"
            android:textColor="@android:color/white"
            android:textSize="18sp" />

    </LinearLayout>
</androidx.cardview.widget.CardView>
```

## AddHabitFragment.java 参考答案

```java
public class AddHabitFragment extends Fragment {
    private HabitViewModel viewModel;
    private EditText etName;
    private int selectedColor = 0xFF6200EE;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_habit, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etName = view.findViewById(R.id.et_name);
        Button btnSave = view.findViewById(R.id.btn_save);
        RadioGroup colorGroup = view.findViewById(R.id.color_group);

        int[] colors = {0xFF6200EE, 0xFF03DAC5, 0xFFFF5722, 0xFF4CAF50};

        colorGroup.setOnCheckedChangeListener((group, checkedId) -> {
            int index = checkedId - R.id.color_0;
            if (index >= 0 && index < colors.length) {
                selectedColor = colors[index];
            }
        });

        viewModel = new ViewModelProvider(requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().getApplication())
        ).get(HabitViewModel.class);

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (!name.isEmpty()) {
                viewModel.insertHabit(new Habit(name, "default", selectedColor));
                Navigation.findNavController(v).navigateUp();
            }
        });
    }
}
```

---

## 常见错误提醒

1. **Adapter 直接操作数据库**：Adapter 应该只负责展示，所有数据操作通过回调通知 Activity/Fragment，再由 ViewModel 处理。
2. **没有实现长按事件**：长按删除需要用 `setOnLongClickListener` 并返回 `true` 表示消费事件。
3. **颜色选择实现复杂**：初学者可能想动态生成颜色选择器，其实用几个 RadioButton 或 Button 就足够了。
4. **删除习惯没有确认对话框**：直接删除容易导致误操作，应先用 AlertDialog 确认。
5. **添加习惯后没有返回列表页**：需要用 `Navigation.findNavController(v).navigateUp()` 或 `popBackStack()`。
