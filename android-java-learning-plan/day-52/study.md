# Day 52（项目实战 Day 3）：核心功能开发

## 学习目标

1. 完成习惯列表展示和打卡功能。
2. 完成添加/编辑习惯功能。
3. 完成习惯详情页。

## 前置知识

- Day 51：基础框架搭建

---

## 1. 习惯列表页（HabitListFragment）

```java
public class HabitListFragment extends Fragment {
    private HabitViewModel viewModel;
    private HabitAdapter adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_habit_list, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add);

        adapter = new HabitAdapter(habit -> {
            viewModel.toggleTodayRecord(habit.id);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().getApplication())
        ).get(HabitViewModel.class);

        viewModel.getAllHabits().observe(getViewLifecycleOwner(), habits -> {
            adapter.setHabits(habits);
        });

        fabAdd.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.action_list_to_add);
        });
    }
}
```

## 2. HabitAdapter

```java
public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.HabitHolder> {
    private List<Habit> habits = new ArrayList<>();
    private OnHabitClickListener listener;

    public interface OnHabitClickListener {
        void onHabitClick(Habit habit);
    }

    public HabitAdapter(OnHabitClickListener listener) {
        this.listener = listener;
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
        holder.cardView.setCardBackgroundColor(habit.color);
        
        // 设置图标（简化：用 TextView 显示图标名称首字母）
        holder.tvIcon.setText(habit.icon.substring(0, 1).toUpperCase());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onHabitClick(habit);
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

## 3. 添加习惯页（AddHabitFragment）

```java
public class AddHabitFragment extends Fragment {
    private HabitViewModel viewModel;
    private EditText etName;
    private Button btnSave;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_habit, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etName = view.findViewById(R.id.et_name);
        btnSave = view.findViewById(R.id.btn_save);

        viewModel = new ViewModelProvider(requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().getApplication())
        ).get(HabitViewModel.class);

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (!name.isEmpty()) {
                Habit habit = new Habit();
                habit.name = name;
                habit.icon = "default";
                habit.color = 0xFF6200EE;
                habit.createdAt = System.currentTimeMillis();
                viewModel.insertHabit(habit);
                Navigation.findNavController(v).navigateUp();
            }
        });
    }
}
```

---

## 今日作业

见 `exercises.md`。
