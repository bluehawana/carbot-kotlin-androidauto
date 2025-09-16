package com.aicarbot.app.car;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.car.app.CarAppService;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.validation.HostValidator;
import androidx.car.app.model.Pane;
import androidx.car.app.model.PaneTemplate;
import androidx.car.app.model.Row;
import androidx.car.app.model.Template;

public class AiCarBotService extends CarAppService {

    @NonNull
    @Override
    public Session onCreateSession() {
        return new Session() {
            @NonNull
            @Override
            public Screen onCreateScreen(@NonNull Intent intent) {
                return new Screen(getCarContext()) {
                    @NonNull
                    @Override
                    public Template onGetTemplate() {
                        Row row = new Row.Builder()
                                .setTitle("CarBot Ready")
                                .addText("Say 'Hello my car' or press mic")
                                .build();

                        Pane pane = new Pane.Builder()
                                .addRow(row)
                                .build();

                        return new PaneTemplate.Builder(pane)
                                .setTitle("CarBot")
                                .build();
                    }
                };
            }
        };
    }

    @NonNull
    @Override
    public HostValidator createHostValidator() {
        // Allow all hosts in development. Consider restricting in production.
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR;
    }
}
