package com.example.telegrambot.listener;

import com.example.telegrambot.entity.NotificationTask;
import com.example.telegrambot.repository.NotificationTaskRepository;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    @Autowired
    private TelegramBot telegramBot;

    @Autowired
    private NotificationTaskRepository notificationTaskRepository;

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        updates.forEach(update -> {
            logger.info("Processing update: {}", update);
            Long chatId = update.message().chat().id();
            String message = update.message().text();
            String[] messageParts = message.split("\n");
            String command = messageParts[0];
            if (command.equals("/schedule") && messageParts.length == 3) {
                String dateTimeString = messageParts[1];
                String text = messageParts[2];

//               logger.info(dateTime + " - " + text);

                LocalDateTime dateTime = LocalDateTime.parse(dateTimeString,
                        DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));

                NotificationTask notificationTask = new NotificationTask();
                notificationTask.setChatId(chatId);
                notificationTask.setDateTime(dateTime);
                notificationTask.setText(text);

                notificationTaskRepository.save(notificationTask);

            }
        });
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
    public void sendNotifications() {
        List<NotificationTask> notificationTasks =
                notificationTaskRepository.findNotificationTasksByDateTime(
                        LocalDateTime.now().withSecond(0).withNano(0));

        for (NotificationTask notificationTask : notificationTasks) {
            SendMessage message = new SendMessage(notificationTask.getChatId(), notificationTask.getText());
            telegramBot.execute(message);
        }

        notificationTaskRepository.deleteAllInBatch(notificationTasks);
    }

}
