import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Friday13 {
    public static void main(String[] args) {
        LocalDate start = LocalDate.of(2000, 10, 13);
        LocalDate end = start.plusYears(400);
        LocalDate previousFriday = start;
        long maxDays = 0;

        for (LocalDate date = start.plusMonths(1);
             !date.isAfter(end);
             date = date.plusMonths(1)) {
            if (date.getDayOfWeek() == DayOfWeek.FRIDAY) {
                long days = ChronoUnit.DAYS.between(previousFriday, date) - 1;
                maxDays = Math.max(maxDays, days);
                previousFriday = date;
            }
        }

        System.out.println(maxDays);
    }
}
