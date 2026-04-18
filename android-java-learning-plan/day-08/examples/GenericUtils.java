public class GenericUtils {

    // 泛型方法：交换数组中两个元素的位置
    public static <T> void swap(T[] array, int i, int j) {
        T temp = array[i];
        array[i] = array[j];
        array[j] = temp;
    }

    // 泛型方法：获取数组中最大值（要求元素可比较）
    public static <T extends Comparable<T>> T max(T[] array) {
        if (array == null || array.length == 0) {
            return null;
        }
        T max = array[0];
        for (int i = 1; i < array.length; i++) {
            if (array[i].compareTo(max) > 0) {
                max = array[i];
            }
        }
        return max;
    }

    public static void main(String[] args) {
        String[] names = {"Charlie", "Alice", "Bob"};
        String maxName = max(names);
        System.out.println("最大值: " + maxName);

        Integer[] nums = {3, 1, 4, 1, 5};
        Integer maxNum = max(nums);
        System.out.println("最大值: " + maxNum);
    }
}
