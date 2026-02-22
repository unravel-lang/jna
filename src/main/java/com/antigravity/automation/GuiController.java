package com.antigravity.automation;

import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.commons.lang3.function.Failable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.imgcodecs.Imgcodecs;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class GuiController {
    private static final Logger logger = LogManager.getLogger(GuiController.class);

    @FXML
    private TextField processNameField;
    @FXML
    private CheckBox forceTopCheckBox;
    @FXML
    private Button toggleButton;
    @FXML
    private TilePane tilePane;
    @FXML
    private ImageView imageView;

    private final AtomicBoolean isCapturing = new AtomicBoolean(false);
    private final AtomicBoolean buttonPressed = new AtomicBoolean(false);
    private BotUtils botUtils;
    private String templateFilePath = null;
    private Stage stage;

    @FXML
    public void initialize() {
        botUtils = Failable.asSupplier(BotUtils::new).get();
    }

    public void setStage(Stage stage) {
        this.stage = stage;
        // Bindings that require stage
        if (imageView != null) {
            imageView.fitWidthProperty().bind(stage.widthProperty().subtract(20));
            imageView.fitHeightProperty().bind(stage.heightProperty().subtract(60));
        }
    }

    @FXML
    private void handleToggleButtonAction() {
        if (isCapturing.get()) {
            stopCapture();
            toggleButton.setText("Start Capture");
        } else {
            startCapture();
            toggleButton.setText("Stop Capture");
        }
    }

    @FXML
    private void handleFileChooseAction() {
        FileChooser fileChooser = new FileChooser();
        FileChooser.ExtensionFilter extFilter = new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpeg", "*.jpg");

        fileChooser.getExtensionFilters().add(extFilter);
        List<File> files = fileChooser.showOpenMultipleDialog(stage);
        if (files == null || files.isEmpty()) {
            return;
        }
        tilePane.getChildren().clear();
        templateFilePath = files.get(0).getAbsolutePath();
        for (File file : files) {
            tilePane.getChildren().add(createThumbnail(file, tilePane));
        }
    }

    private void startCapture() {
        isCapturing.set(true);
        String pName = processNameField.getText();
        var refObj = new Object() {
            boolean needMove = true;
            long lastScreenMatchCalculateTime = 0;
            RetUnion ret = WindowUtils.findWindowRect(pName);
        };

        Thread captureThread = new Thread(() -> {
            while (isCapturing.get()) {
                try {
                    if (refObj.ret == null) {
                        logger.info("找不到对应的窗口！！");
                        TimeUnit.MILLISECONDS.sleep(1000);
                        refObj.ret = WindowUtils.findWindowRect(pName);
                        if (refObj.ret == null) {
                            return;
                        }
                    }
                    boolean forceTop = forceTopCheckBox.isSelected();
                    if (forceTop) {
                        Platform.runLater(() -> forceTopCheckBox.setSelected(false));
                    }

                    BufferedImage image = botUtils.captureScreen(refObj.ret, forceTop);
                    long currentTimeMillis = System.currentTimeMillis();
                    if (currentTimeMillis - refObj.lastScreenMatchCalculateTime > 1000L) {
                        logger.debug("开始识别图片");
                        refObj.lastScreenMatchCalculateTime = currentTimeMillis;
                        if (!buttonPressed.get()) {
                            Rectangle windowRect = refObj.ret.getRectangle();
                            ImageUtils.ImageMatchUnion matchUnion = ImageUtils.findImage(image, templateFilePath);
                            Point matchPoint = Optional.ofNullable(matchUnion)
                                    .map(ImageUtils.ImageMatchUnion::points)
                                    .filter(x -> !x.isEmpty())
                                    .map(List::getFirst)
                                    .orElse(null);
                            if (matchPoint != null) {
//                                int clickX = windowRect.x + (int) matchPoint.x;
//                                int clickY = windowRect.y + (int) matchPoint.y;
//                                botUtils.click(clickX, clickY);
//                                buttonPressed.set(true);
                                imageToShow(matchUnion.matchImageMark());
                            }
                        }
//                        botUtils.mouseWheel(refObj.ret.getRectangle(), 3, refObj.needMove);
                        refObj.needMove = false;
                    }


                    Thread.sleep(40); // 30 FPS
                } catch (Exception e) {
                    logger.error("获取窗口屏幕异常", e);
                }
            }
        });
        captureThread.setDaemon(true);
        captureThread.start();
    }

    private void imageToShow(BufferedImage image) {
        Image fxImage = SwingFXUtils.toFXImage(image, null);

        Platform.runLater(() -> {
            imageView.setImage(fxImage);
        });
    }

    public void stopCapture() {
        isCapturing.set(false);
        buttonPressed.set(false);
    }

    private StackPane createThumbnail(File file, TilePane parent) {
        Image image = new Image(
                file.toURI().toString(),
                150, 90,
                true,
                true,
                true
        );

        ImageView iv = new ImageView(image);
        iv.setFitWidth(150);
        iv.setFitHeight(90);
        iv.setPreserveRatio(true);

        Button delBtn = new Button("✖");
        delBtn.setStyle(
                "-fx-background-color: red;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 12;" +
                        "-fx-padding: 2 6 2 6;"
        );

        delBtn.setOnAction(e -> parent.getChildren().remove(
                ((Button) e.getSource()).getParent()
        ));

        StackPane wrapper = new StackPane(iv, delBtn);
        StackPane.setAlignment(delBtn, Pos.TOP_RIGHT);
        StackPane.setMargin(delBtn, new Insets(5));

        return wrapper;
    }
}
