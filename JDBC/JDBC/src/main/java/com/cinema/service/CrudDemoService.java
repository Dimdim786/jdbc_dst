package com.cinema.service;

import com.cinema.dao.*;
import com.cinema.model.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CrudDemoService {

    private final VisitorDao visitorDao = new VisitorDao();
    private final HallDao hallDao = new HallDao();
    private final SeatDao seatDao = new SeatDao();
    private final FilmDao filmDao = new FilmDao();
    private final GenreDao genreDao = new GenreDao();
    private final ScreeningDao screeningDao = new ScreeningDao();
    private final TicketDao ticketDao = new TicketDao();

    // CREATE

    public void demoCreate() throws SQLException {
        System.out.println("=== CREATE — Создание записей ===");

        Visitor visitor = new Visitor("Тестов Тест", "+79991112233", "test@test.ru");
        int visitorId = visitorDao.insert(visitor);
        System.out.printf("Создан посетитель: id=%d, %s%n", visitorId, visitor.getName());

        Film film = new Film("Тестовый Фильм", LocalTime.of(1, 45));
        int filmId = filmDao.insert(film);
        System.out.printf("Создан фильм: id=%d, '%s', %s%n", filmId, film.getTitle(), film.getDuration());

        filmDao.addGenre(filmId, 1);
        filmDao.addGenre(filmId, 2);
        List<Genre> genres = filmDao.findGenresByFilm(filmId);
        System.out.printf("Привязаны жанры к фильму: %s%n",
                genres.stream().map(Genre::getName).toList());

        Screening screening = new Screening(0, (short) 1, filmId,
                OffsetDateTime.of(2026, 4, 27, 20, 0, 0, 0, ZoneOffset.ofHours(3)),
                BigDecimal.valueOf(500));
        int screeningId = screeningDao.insert(screening);
        System.out.printf("Создан сеанс: id=%d, зал=1, %s, цена=500₽%n",
                screeningId, screening.getDateTime());

        System.out.println();
    }

    // READ

    public void demoRead() throws SQLException {
        System.out.println("=== READ — Чтение данных ===");

        System.out.println("Все посетители:");
        System.out.printf("%-5s %-20s %-16s %-25s%n", "ID", "Имя", "Телефон", "Email");
        for (Visitor v : visitorDao.findAll()) {
            System.out.printf("%-5d %-20s %-16s %-25s%n",
                    v.getId(), v.getName(), v.getPhone(), v.getEmail());
        }

        System.out.println("\nВсе фильмы:");
        System.out.printf("%-5s %-22s %-14s %-30s%n", "ID", "Название", "Длительность", "Жанры");
        for (Film f : filmDao.findAll()) {
            String genres;
            try {
                genres = filmDao.findGenresByFilm(f.getId()).stream()
                        .map(Genre::getName).toList().toString();
            } catch (SQLException e) {
                genres = "?";
            }
            System.out.printf("%-5d %-22s %-14s %-30s%n",
                    f.getId(), truncate(f.getTitle(), 21), f.getDuration(), truncate(genres, 29));
        }

        System.out.println("\nВсе залы:");
        System.out.printf("%-5s %-16s %-13s %-10s%n", "№", "Название", "Вместимость", "Тип");
        for (Hall h : hallDao.findAll()) {
            System.out.printf("%-5d %-16s %-13d %-10s%n",
                    h.getId(), h.getName(), h.getCapacity(), h.getTypeName());
        }

        System.out.println("\nПоиск посетителя по id=1:");
        visitorDao.findById(1).ifPresentOrElse(
                v -> System.out.println(v),
                () -> System.out.println("Не найден")
        );

        System.out.println("\nПоиск места: место=5, зал=1:");
        seatDao.findByKey((short) 5, (short) 1).ifPresentOrElse(
                s -> System.out.println(s),
                () -> System.out.println("Не найдено")
        );

        System.out.println();
    }

    // UPDATE

    public void demoUpdate() throws SQLException {
        System.out.println("=== UPDATE — Обновление данных ===");

        visitorDao.findById(1).ifPresent(v -> {
            String oldEmail = v.getEmail();
            v.setEmail("updated@mail.ru");
            try {
                boolean ok = visitorDao.update(v);
                System.out.printf("Обновлён email посетителя id=1: '%s' → '%s' (успех=%b)%n",
                        oldEmail, v.getEmail(), ok);
            } catch (SQLException e) {
                System.out.println("Ошибка обновления: " + e.getMessage());
            }
        });

        filmDao.findById(1).ifPresent(f -> {
            String oldTitle = f.getTitle();
            f.setTitle("Интерстеллар: Режиссёрская");
            try {
                boolean ok = filmDao.update(f);
                System.out.printf("Обновлён фильм id=1: '%s' → '%s' (успех=%b)%n",
                        oldTitle, f.getTitle(), ok);
                f.setTitle(oldTitle);
                filmDao.update(f);
            } catch (SQLException e) {
                System.out.println("Ошибка обновления: " + e.getMessage());
            }
        });

        System.out.println();
    }

    // DELETE

    public void demoDelete() throws SQLException {
        System.out.println("=== DELETE — Удаление данных ===");

        Visitor temp = new Visitor("Удали Меня", "+70000000000", "delete@me.ru");
        int tempId = visitorDao.insert(temp);
        System.out.printf("Создан временный посетитель id=%d%n", tempId);

        boolean deleted = visitorDao.delete(tempId);
        System.out.printf("Удалён посетитель id=%d (успех=%b)%n", tempId, deleted);

        boolean notFound = visitorDao.delete(99999);
        System.out.printf("Удаление несуществующего id=99999 (успех=%b)%n", notFound);

        System.out.println();
    }

    // BATCH INSERT

    public void demoBatchInsert() throws SQLException {
        System.out.println("=== BATCH INSERT — Массовая вставка ===");

        Hall newHall = new Hall((short) 0, "Тестовый зал", (short) 20, (short) 1);
        short hallId = hallDao.insert(newHall);
        System.out.printf("Создан зал: id=%d, '%s'%n", hallId, newHall.getName());

        List<Seat> seats = new java.util.ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            seats.add(new Seat((short) i, hallId, (short) ((i - 1) / 5 + 1),
                    (short) 1, BigDecimal.valueOf(1.00)));
        }

        long start = System.nanoTime();
        int count = seatDao.batchInsert(seats);
        long elapsed = (System.nanoTime() - start) / 1_000_000;

        System.out.printf("Вставлено %d мест за %d мс (batch)%n", count, elapsed);

        hallDao.delete(hallId);
        System.out.printf("Зал id=%d удалён (CASCADE удалил места)%n", hallId);

        System.out.println();
    }

    // TRANSACTION

    public void demoTransaction() throws SQLException {
        System.out.println("=== TRANSACTION — Покупка билета ===");
        System.out.println("Попытка купить билет: посетитель=1, сеанс=1, место=1, зал=1");

        try {
            int ticketId = ticketDao.purchaseTicket(1, 1, (short) 1, (short) 1);
            System.out.printf("Билет куплен! id=%d%n", ticketId);

            System.out.println("Повторная покупка того же места...");
            try {
                ticketDao.purchaseTicket(2, 1, (short) 1, (short) 1);
            } catch (SQLException e) {
                System.out.printf("Ожидаемая ошибка: %s%n", e.getMessage());
            }

            ticketDao.delete(ticketId);
        } catch (SQLException e) {
            System.out.printf("Место уже занято: %s%n", e.getMessage());
        }

        System.out.println();
    }

    // Утилита

    public static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    public int demoCreateGenre() throws SQLException{
        System.out.println("=== 1. CREATE: Создание нового жанра ===");

        Genre musical = new Genre("Мюзикл");
        int newId = genreDao.insert(musical);

        System.out.println("Создан жанр: " + musical);
        System.out.println("Присвоенный id: " + newId);
        System.out.println();

        return newId;
    }

    public void demoReadGenre() throws SQLException {
        System.out.println("=== 2. READ: Все жанры в таблице ===");

        List<Genre> genres = genreDao.findAll();

        if (genres.isEmpty()) {
            System.out.println("Таблица жанров пуста");
        } else {
            System.out.println("Найдено жанров: " + genres.size());
            for (Genre genre : genres) {
                System.out.println("  " + genre);
            }
        }
        System.out.println();
    }

    public void demoUpdateGenre() throws SQLException {
        System.out.println("=== 3. UPDATE: Обновить жанр ===");

        Optional<Genre> oldGenre = genreDao.findById(11);

        if (oldGenre.isPresent()) {
            Genre currentGenre = oldGenre.get();
            System.out.println("Текущее название: " + currentGenre.getName());

            currentGenre.setName("Музыкальный");
            boolean update = genreDao.update(currentGenre);

            if (update) {
                Optional<Genre> newGenre = genreDao.findById(11);
                newGenre.ifPresent(g -> System.out.println("Жанр был обновлен: " + g));
            }
            else{
                System.out.println("Не удалось обновить жанр");
            }
        }
        else{
            System.out.println("Жанр с id: 11 не найден");
        }

        System.out.println();
    }

    public void demoDeleteGenre() throws SQLException {
        System.out.println("=== 4. DELETE: Удалить жанр ===");

        int id = 11;
        Optional<Genre> genre = genreDao.findById(id);

        if (genre.isPresent()) {
            genreDao.delete(id);
            System.out.println("Жанр был удален");
        }
        else {
            System.out.println("Жанр с id: 11 не найден");
        }

        System.out.println();
    }

    public void demoFindVisitorByEmail() throws SQLException {
        System.out.println("=== FIND BY EMAIL: Найти посетителя по email ===");

        String email = "ivanov@mail.ru";

        Optional<Visitor> visitor = visitorDao.findByEmail(email);

        if (visitor.isEmpty()) {
            System.out.println("Посетитель не найден");
        } else {
            System.out.println("Посетитель найден: " + visitor.toString());
        }
        System.out.println();
    }

    public void demoBatchInsertSeat() throws SQLException{
        System.out.println("=== BATCH INSERT: Массовая вставка мест ===");

        Hall testHall = new Hall((short) 0,"Тестовый зал", (short) 40, (short) 1);
        short newID = hallDao.insert(testHall);

        System.out.println("Создан зал: " + testHall);
        System.out.println("Присвоенный id: " + newID);

        List<Seat> seats = new ArrayList<>();

        for (int i = 1; i <= 15; i++) {
            int row = (i - 1)/ 5 + 1;
            int type = (row == 3) ? 1 : 2;
            if (i >= 10){
                seats.add(new Seat((short) i, newID, (short) row, (short) type, BigDecimal.valueOf(1.50)));
            }
            else{
                seats.add(new Seat((short) i, newID, (short) row, (short) type, BigDecimal.valueOf(1.00)));
            }
        }

        long start = System.nanoTime();
        int count = seatDao.batchInsert(seats);
        long end = (System.nanoTime() - start) / 1000000;

        System.out.printf("Вставлено %d мест за %d миллисекунд", count, end);
    }

    public void demoPurchaseMultipleTickets() throws SQLException{
        System.out.println("=== Покупка билетов на соседние места ===");

        try {
            int countTicket = ticketDao.purchaseMultipleTickets(1, 2, (short) 1, (short) 2, (short) 1);
            System.out.printf("Куплено %d билетов", countTicket);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        System.out.println();
    }
}

