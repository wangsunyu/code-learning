import java.util.ArrayList;
import java.util.List;

public class LambdaDemo {

    interface OnItemClickListener {
        void onItemClick(int position, String item);
    }

    static class ListView {
        private List<String> items = new ArrayList<>();
        private OnItemClickListener listener;

        public void addItem(String item) {
            items.add(item);
        }

        public void setOnItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        public void clickItem(int position) {
            if (position >= 0 && position < items.size() && listener != null) {
                listener.onItemClick(position, items.get(position));
            }
        }
    }

    public static void main(String[] args) {
        ListView listView = new ListView();
        listView.addItem("Apple");
        listView.addItem("Banana");
        listView.addItem("Cherry");

        // 使用 Lambda 设置监听器
        listView.setOnItemClickListener((position, item) -> {
            System.out.println("点击了第 " + position + " 项: " + item);
        });

        listView.clickItem(0);
        listView.clickItem(2);
    }
}
