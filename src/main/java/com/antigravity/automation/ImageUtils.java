package com.antigravity.automation;

import nu.pattern.OpenCV;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ImageUtils {

    private static final Logger log = LogManager.getLogger(ImageUtils.class);

    static {
        OpenCV.loadLocally();
    }

    public static ImageMatchUnion findImage(BufferedImage screenCapture, String templatePath) throws IOException {
        if (StringUtils.isBlank(templatePath) || !new File(templatePath).exists() || new File(templatePath).length() == 0) {
            log.error("模板文件{}地址不存在或文件为空", templatePath);
            return null;
        }

        // bufferedImage 转换为mat
        Mat source = bufferedImageToMat(screenCapture);
        Mat template = Imgcodecs.imread(templatePath);
        Mat srcGray = new Mat();
        Mat tplGray = new Mat();
        Mat srcE = new Mat();
        Mat tplE = new Mat();
        // 灰度化
        Imgproc.cvtColor(source, srcGray, Imgproc.COLOR_BGR2GRAY);
        Imgproc.cvtColor(template, tplGray, Imgproc.COLOR_BGR2GRAY);
        // 边缘检测
        Imgproc.Canny(srcGray, srcE, 50,150);
        Imgproc.Canny(tplGray, tplE, 50,150);

        if (template.empty()) {
            System.err.println("Template image not found at: " + templatePath);
            return null;
        }

        // Create result matrix
        int resultCols = source.cols() - template.cols() + 1;
        int resultRows = source.rows() - template.rows() + 1;
        Mat result = new Mat(resultRows, resultCols, CvType.CV_32FC1);

        // Perform template matching
        Imgproc.matchTemplate(srcE, tplE, result, Imgproc.TM_CCOEFF_NORMED);
        List<Point> points = new ArrayList<>();

        for (int y = 0; y < result.rows(); y++) {
            for (int x = 0; x < result.cols(); x++) {
                double val = result.get(y, x)[0];
                if (val >= 0.75) {
                    points.add(new Point(x + template.cols() / 2, y + template.rows() / 2));
                }
            }
        }
        if (!points.isEmpty()) {
            BufferedImage bufferedImage = drawMatchImage(source, template, points);
            return new ImageMatchUnion(points, bufferedImage);
        }
//        // Find best match
//        Core.MinMaxLocResult mmr = Core.minMaxLoc(result);
//
//        // 获取相似度
//        if (mmr.maxVal >= 0.75) {
//            Point matchLoc = mmr.maxLoc;
//            // 返回相似度最高的点
//            //            drawMatchAndSave(source,template,point,"C:\\temp\\save_match.png");
//            return new Point(matchLoc.x + template.cols() / 2, matchLoc.y + template.rows() / 2);
//        }

        return null;
    }

    /**
     * 在源图上标记匹配位置，并保存到新文件
     *
     * @param src 源图 Mat
     * @param tpl 模板 Mat
     * @param match 匹配中心坐标 Point
     * @param savePath 保存路径
     */
    public static void drawMatchAndSave(Mat src, Mat tpl, Point match, String savePath) {
        if (match == null) return;

        matchRegionMark(src, tpl, List.of(match));

        // 保存到文件
        Imgcodecs.imwrite(savePath, src);
    }

    private static void matchRegionMark(Mat src, Mat tpl, List<Point> matches) {
        for (Point point : matches) {
            // 左上角
            int x = (int)(point.x - tpl.cols()/2.0);
            int y = (int)(point.y - tpl.rows()/2.0);

            // 右下角
            int x2 = x + tpl.cols();
            int y2 = y + tpl.rows();

            // 画矩形（绿色，2像素粗细）
            Imgproc.rectangle(src, new Point(x, y), new Point(x2, y2),
                    new Scalar(0, 255, 0), 2);
        }

    }

    public static BufferedImage drawMatchImage(Mat src, Mat tpl, List<Point> matches) {

        matchRegionMark(src, tpl, matches);
        int type = BufferedImage.TYPE_BYTE_GRAY;

        if (src.channels() == 3) {
            type = BufferedImage.TYPE_3BYTE_BGR;
        }

        int bufferSize = src.channels() * src.cols() * src.rows();
        byte[] buffer = new byte[bufferSize];
        src.get(0, 0, buffer); // 获取所有像素

        BufferedImage image = new BufferedImage(src.cols(), src.rows(), type);
        final byte[] targetPixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
        System.arraycopy(buffer, 0, targetPixels, 0, buffer.length);

        return image;
    }

    /***
     * BUFFEREDIMAGE 转为mat
     * @param bi
     * @return
     * @throws IOException
     */
    private static Mat bufferedImageToMat(BufferedImage bi) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        ImageIO.write(bi, "png", byteArrayOutputStream);
        byteArrayOutputStream.flush();
        return Imgcodecs.imdecode(new MatOfByte(byteArrayOutputStream.toByteArray()), Imgcodecs.IMREAD_COLOR);
    }

    public record ImageMatchUnion(List<Point> points, BufferedImage matchImageMark) {

    }
}
