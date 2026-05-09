
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.awt.image.RescaleOp;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

/**
 *
 * @author CZ 3
 */

public class FullSizeImageFrame extends JFrame {

    private JPanel imgPanel, blurPanel;
    private JButton uploadImage, saveImage, closeButton, rotateLeft, rotateRight, cropImage, resetButton, blurImage, blurMinus;
    private JSlider brightnessSlider;
    private BufferedImage uploadedImage, originalImage, adjustedImage, displayedImage, croppedImage;
    private float currentBrightness = 1.0f;
    private int brightnessValue = 0;
    private int selectionX = -1, selectionY = -1, selectionWidth = 0, selectionHeight = 0;
    private boolean hasSelection = false; // To check if a selection is active
    private int currentBlurLevel = 0;

    private int cropStartX, cropStartY, cropEndX, cropEndY;
    private boolean cropping = false;
    private double zoomLevel = 1.0;
    private double rotationAngle = 0;
    private final int PADDING = 0;  // Padding around the image
    private int offsetX = 0, offsetY = 0;  // Offsets for dragging image
    private int dragStartX = 0, dragStartY = 0;  // Initial position when dragging starts

    public FullSizeImageFrame() {
        setTitle("MAD EDITING");
        setSize(800, 600);
        setLocationRelativeTo(null); // Center the window
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        imgPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (uploadedImage != null) {
                    int panelWidth = getWidth() - 2 * PADDING;
                    int panelHeight = getHeight() - 2 * PADDING;

                    int imageWidth = (int) (uploadedImage.getWidth() * zoomLevel);
                    int imageHeight = (int) (uploadedImage.getHeight() * zoomLevel);

                    Graphics2D g2d = (Graphics2D) g;

                    // Center the image and rotate only the image
                    g2d.translate(getWidth() / 2, getHeight() / 2);
                    g2d.rotate(Math.toRadians(rotationAngle));  // Rotate the image
                    g2d.translate(-getWidth() / 2, -getHeight() / 2);

                    // Draw the image
                    int x = (getWidth() - imageWidth) / 2 + offsetX;
                    int y = (getHeight() - imageHeight) / 2 + offsetY;
                    g2d.drawImage(uploadedImage, x, y, imageWidth, imageHeight, null);
                }

                // Draw the selection rectangle (without rotation)
                if (cropping) {
                    int x = Math.min(cropStartX, cropEndX);
                    int y = Math.min(cropStartY, cropEndY);
                    int width = Math.abs(cropEndX - cropStartX);
                    int height = Math.abs(cropEndY - cropStartY);

                    g.setColor(Color.RED);
                    ((Graphics2D) g).setStroke(new BasicStroke(2));  // Thicker border for visibility
                    g.drawRect(x, y, width, height);
                }

                if (hasSelection) {
                    // The selection rectangle stays linear and is not affected by the image's rotation
                    g.setColor(Color.RED);
                    ((Graphics2D) g).setStroke(new BasicStroke(2));  // Thicker border for visibility
                    int x = Math.min(cropStartX, cropEndX);
                    int y = Math.min(cropStartY, cropEndY);
                    int width = Math.abs(cropEndX - cropStartX);
                    int height = Math.abs(cropEndY - cropStartY);
                    g.drawRect(x, y, width, height);
                }
            }
        };
        imgPanel.setBackground(Color.WHITE);
        imgPanel.setPreferredSize(new Dimension(800, 400));

        uploadImage = new JButton("Upload Image");
        saveImage = new JButton("Save Image");
        closeButton = new JButton("Close");
        rotateLeft = new JButton("Rotate Left");
        rotateRight = new JButton("Rotate Right");
        cropImage = new JButton("Crop Image");
        resetButton = new JButton("Reset");
        blurImage = new JButton("Blur Image");
        blurMinus = new JButton("Blur --");

        styleButton(uploadImage, "#4D59E6", "#ffffff");
        styleButton(saveImage, "#4D59E6", "#ffffff");
        styleButton(rotateLeft, "#4D59E6", "#ffffff");
        styleButton(rotateRight, "#4D59E6", "#ffffff");
        styleButton(cropImage, "#4D59E6", "#ffffff");
        styleButton(resetButton, "#4D59E6", "#ffffff");
        styleButton(blurImage, "#4D59E6", "#ffffff");
        styleButton(blurMinus, "#4D59E6", "#ffffff");
        styleButton(closeButton, "#FF0000", "#ffffff");

        brightnessSlider = new JSlider(-1, 100, -1);
//        brightnessSlider = new JSlider(-100, 100, 0); // Brightness range: -100 to 100

        brightnessSlider.setPreferredSize(new Dimension(300, brightnessSlider.getPreferredSize().height)); // Adjust length

        // Upload Image Action
        uploadImage.addActionListener(e -> uploadImageAction());
        // Blur Image
        blurImage.addActionListener(e -> applyBlur());
        // Revert back
        blurMinus.addActionListener(e -> decreaseBlur());
        // Save Image Action
        saveImage.addActionListener(e -> saveImageAction());

        // Close Button Action
        closeButton.addActionListener(e -> System.exit(0));

        // Rotate Left Action
        rotateLeft.addActionListener(e -> {
            rotationAngle -= 1;
            imgPanel.repaint();
        });

        // Rotate Right Action
        rotateRight.addActionListener(e -> {
            rotationAngle += 1;
            imgPanel.repaint();
        });

        // Brightness Slider Action
        brightnessSlider.addChangeListener(e -> {
            brightnessValue = brightnessSlider.getValue();  // Get the current slider value
            if (brightnessValue >= 0) {
                // When increasing brightness
                adjustBrightness(brightnessValue);  // Adjust brightness based on slider value
            } else {
                // When decreasing brightness
                if (uploadedImage != null && originalImage != null) {
                    // Gradually reduce the brightness towards the original image state
                    currentBrightness = 1.0f; // Reset to original state gradually
                    RescaleOp rescaleOp = new RescaleOp(currentBrightness, 0, null);
                    displayedImage = rescaleOp.filter(originalImage, null);  // Apply rescaling to revert brightness

                    uploadedImage = displayedImage;  // Update the displayed image
                }
            }
            imgPanel.repaint();  // Repaint to show the updated brightness
        });
        // Method to adjust the brightness of the imag

        // MouseListener for dragging functionality
        imgPanel.addMouseListener(
                new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e
            ) {
                // Record the initial mouse position when dragging starts
                dragStartX = e.getX() - offsetX; // Adjust offset based on current image position
                dragStartY = e.getY() - offsetY;
            }
        }
        );

        // MouseWheelListener for zoom in/out using scroll wheel
        imgPanel.addMouseWheelListener(e
                -> {
            int notches = e.getWheelRotation();
            if (notches < 0) {
                // Zoom in
                zoomLevel *= 1.1; // Increase the zoom level by 10%
            } else {
                // Zoom out
                zoomLevel /= 1.1; // Decrease the zoom level by 10%
            }

            imgPanel.repaint();
        }
        );

        // Reset Button Action
        resetButton.addActionListener(e
                -> resetAll());

        // Layout Setup with GridBagLayout for flexible placement
        JPanel buttonPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);  // Padding around buttons

        // Add Image Control Buttons
        gbc.gridx = 0;
        gbc.gridy = 0;

        buttonPanel.add(uploadImage, gbc);

        gbc.gridx = 1;

        buttonPanel.add(saveImage, gbc);

        gbc.gridx = 2;

        buttonPanel.add(cropImage, gbc);

        gbc.gridx = 3;

        buttonPanel.add(rotateLeft, gbc);

        gbc.gridx = 4;

        buttonPanel.add(rotateRight, gbc);

        // Add Reset Button adjacent to Close Button
        gbc.gridx = 5;

        buttonPanel.add(resetButton, gbc);

        gbc.gridx = 6;
        buttonPanel.add(closeButton, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;

        buttonPanel.add(blurImage, gbc);

        gbc.gridx = 1;
        gbc.gridy = 2;

        buttonPanel.add(blurMinus, gbc);

        gbc.gridx = 3;
        gbc.gridy = 2;
        gbc.gridwidth = 7;

        buttonPanel.add(brightnessSlider, gbc);

        // Add padding to the button panel by wrapping it in another panel
        JPanel paddedButtonPanel = new JPanel(new BorderLayout());

        paddedButtonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); // Padding around buttons panel
        paddedButtonPanel.add(buttonPanel, BorderLayout.CENTER);

        add(imgPanel, BorderLayout.CENTER);
        add(paddedButtonPanel, BorderLayout.SOUTH);

        imgPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (cropping) {
                    // Record the starting point of the crop
                    cropStartX = e.getX();
                    cropStartY = e.getY();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (cropping) {
                    // Record the end point of the crop and finalize the selection
                    cropEndX = e.getX();
                    cropEndY = e.getY();

                    // Ensure the selection box is valid
                    selectionX = Math.min(cropStartX, cropEndX);
                    selectionY = Math.min(cropStartY, cropEndY);
                    selectionWidth = Math.abs(cropEndX - cropStartX);
                    selectionHeight = Math.abs(cropEndY - cropStartY);

                    hasSelection = true;  // Set that selection has been made
                    cropping = false;     // Disable cropping mode after selection
                    imgPanel.setCursor(Cursor.getDefaultCursor()); // Reset cursor
                    imgPanel.repaint();  // Repaint to display the selection
                }
            }
        });

        imgPanel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (cropping) {
                    // Update the crop area while dragging the mouse
                    cropEndX = e.getX();
                    cropEndY = e.getY();
                    imgPanel.repaint();  // Repaint to show the current selection area
                }
            }
        });

        // Button to save cropped image
        cropImage.addActionListener(e -> {
//            if (!hasSelection) {
            // Enter cropping mode
            cropping = true; // Enable cropping mode
            imgPanel.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)); // Change cursor to crosshair
        }
        );

    }

    private void applyBlur() {
        if (uploadedImage != null) {
            if (originalImage == null) {
                // Save the original image only once
                originalImage = new BufferedImage(uploadedImage.getWidth(), 
                        uploadedImage.getHeight(), uploadedImage.getType());
                Graphics2D g2d = originalImage.createGraphics();
                g2d.drawImage(uploadedImage, 0, 0, null);
                g2d.dispose();
            }

            int radius = currentBlurLevel + 1; // Increase blur intensity
            int size = radius * 2 + 1;
            float[] data = new float[size * size];
            for (int i = 0; i < data.length; i++) {
                data[i] = 1.0f / data.length;
            }

            BufferedImage blurredImage = new BufferedImage
        (uploadedImage.getWidth(), uploadedImage.getHeight(), uploadedImage.getType());
            Graphics2D g2d = blurredImage.createGraphics();
            g2d.drawImage(uploadedImage, 0, 0, null);
            g2d.dispose();

            BufferedImageOp blurOp = new ConvolveOp(new Kernel(size, size, data), 
                    ConvolveOp.EDGE_NO_OP, null);
            uploadedImage = blurOp.filter(originalImage, null); // Use originalImage to prevent cumulative blurring
            currentBlurLevel = radius; // Update the current blur level
            repaint();
        } else {
           JOptionPane.showMessageDialog(this, "Please upload an image first.");
        }
    }

    private void decreaseBlur() {
        if (uploadedImage != null && originalImage != null) {
            // Define steps for gradually reverting blur
            int steps = 5; // Number of levels to revert
            int blurRadius = currentBlurLevel - 1; // Decrease blur level
            blurRadius = Math.max(0, blurRadius); // Ensure radius doesn't go below 0

            if (blurRadius == 0) {
                uploadedImage = new BufferedImage(originalImage.getWidth(), 
                        originalImage.getHeight(), originalImage.getType());
                Graphics2D g2d = uploadedImage.createGraphics();
                g2d.drawImage(originalImage, 0, 0, null);
                g2d.dispose();
                repaint();
                JOptionPane.showMessageDialog(this, "Blur fully reverted to the original image.");
                return;
            }

            int size = blurRadius * 2 + 1;
            float[] data = new float[size * size];
            for (int i = 0; i < data.length; i++) {
                data[i] = 1.0f / data.length;
            }

            BufferedImageOp blurOp = new ConvolveOp(new Kernel(size, size, data), ConvolveOp.EDGE_NO_OP, null);
            uploadedImage = blurOp.filter(originalImage, null);

            repaint();

            currentBlurLevel = blurRadius;
        } else {
            JOptionPane.showMessageDialog(this, "Image must be added-blurred be errors");
        }
    }

    private void adjustBrightness(int brightnessValue) {
        if (uploadedImage != null) {
            // If the original image is not set, save the original image
            if (originalImage == null) {
                originalImage = new BufferedImage(uploadedImage.getWidth(), 
                        uploadedImage.getHeight(), uploadedImage.getType());
                Graphics2D g2d = originalImage.createGraphics();
                g2d.drawImage(uploadedImage, 0, 0, null);
                g2d.dispose();
            }

            // Calculate brightness adjustment factor
            float scaleFactor = (brightnessValue + 100) / 100.0f; // Convert the range (-100 to 100) to (0 to 2)

            // Apply brightness adjustment using RescaleOp (multiply pixel values by scaleFactor)
            RescaleOp rescaleOp = new RescaleOp(scaleFactor, 0, null); // Scale with no offset
            displayedImage = rescaleOp.filter(originalImage, null); // Apply filter to create a brightness-adjusted image

            // Update the displayed image based on the adjusted brightness
            uploadedImage = displayedImage;

            // Update the current brightness value to keep track of it
            currentBrightness = scaleFactor;
        }
    }
// Method to clamp the color value to be between 0 and 255

    private int clamp(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }

    private void resetAll() {
        hasSelection = false;
        uploadedImage = null; // Clear the uploaded image
        zoomLevel = 1.0;      // Reset zoom level to default
        rotationAngle = 0;    // Reset rotation angle to default
        offsetX = 0;          // Reset horizontal image offset
        offsetY = 0;          // Reset vertical image offset
        imgPanel.repaint();    // Repaint to clear the image
    }

    private void uploadImageAction() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setAcceptAllFileFilterUsed(false);
        fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter
        ("PNG & JPG Images", "png", "jpg"));

        String userHome = System.getProperty("user.home");
        File downloadsDir = new File(userHome, "Downloads");
        if (downloadsDir.exists() && downloadsDir.isDirectory()) {
            fileChooser.setCurrentDirectory(downloadsDir);
        }

        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            try {
                uploadedImage = ImageIO.read(selectedFile);
                originalImage = new BufferedImage(uploadedImage.getWidth(),
                        uploadedImage.getHeight(), uploadedImage.getType());
                // Copy the uploaded image to originalImage
                Graphics2D g2d = originalImage.createGraphics();
                g2d.drawImage(uploadedImage, 0, 0, null);
                g2d.dispose();
                imgPanel.repaint();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error loading image", "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void revertBrightness() {
        if (uploadedImage != null && originalImage != null) {
            // If the current brightness is greater than 1, reduce it gradually
            if (currentBrightness > 1.0f) {
                currentBrightness -= 0.1f;  // Gradually decrease the brightness
            }

            // Apply rescale operation to reduce brightness towards the original image
            RescaleOp rescaleOp = new RescaleOp(currentBrightness, 0, null);
            displayedImage = rescaleOp.filter(originalImage, null);  // Apply rescaling to revert brightness

            uploadedImage = displayedImage;  // Update the displayed image
            imgPanel.repaint();  // Repaint to show the updated brightness
        }
    }

    private void styleButton(JButton button, String backgroundColor, String foregroundColor) {
        button.setForeground(Color.decode(foregroundColor));
        button.setBackground(Color.decode(backgroundColor));
        button.setBorder(null);
        button.setBorder(new EmptyBorder(10, 20, 10, 20));
    }

    private void saveImageAction() {
        if (uploadedImage == null) {
            JOptionPane.showMessageDialog(this, "No image to save!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Check if there's an active selection for cropping
        BufferedImage finalImage;
        if (hasSelection) {
            // Crop the image based on the selection coordinates using float for precision
            float cropX = Math.min(cropStartX, cropEndX);
            float cropY = Math.min(cropStartY, cropEndY);
            float cropWidth = Math.abs(cropEndX - cropStartX);
            float cropHeight = Math.abs(cropEndY - cropStartY);

            // Adjust for zoom level by dividing the selected coordinates by the zoom level
            cropX /= zoomLevel;
            cropY /= zoomLevel;
            cropWidth /= zoomLevel;
            cropHeight /= zoomLevel;

            // Ensure the crop area is within the image bounds
            cropWidth = Math.min(cropWidth, uploadedImage.getWidth() - cropX);
            cropHeight = Math.min(cropHeight, uploadedImage.getHeight() - cropY);

            // Convert the float coordinates back to int for image operations
            int cropXInt = Math.round(cropX);
            int cropYInt = Math.round(cropY);
            int cropWidthInt = Math.round(cropWidth);
            int cropHeightInt = Math.round(cropHeight);

            finalImage = uploadedImage.getSubimage(cropXInt, cropYInt, 
                    cropWidthInt, cropHeightInt);  // Crop the image
        } else {
            // If no selection, use the full image
            finalImage = uploadedImage;
        }

        // Get the panel's visible area dimensions
        int panelWidth = imgPanel.getWidth() - 2 * PADDING;
        int panelHeight = imgPanel.getHeight() - 2 * PADDING;

        // Calculate the scaled dimensions based on zoom level
        int imageWidth = (int) (finalImage.getWidth() * zoomLevel);
        int imageHeight = (int) (finalImage.getHeight() * zoomLevel);

        // Create a new BufferedImage to represent the final visible image
        BufferedImage savedImage = new BufferedImage(panelWidth, panelHeight, 
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = savedImage.createGraphics();

        // Set background color to white (or whatever you need)
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, panelWidth, panelHeight);

        // Apply transformations (rotation, zoom, and brightness)
        g2d.translate(savedImage.getWidth() / 2, savedImage.getHeight() / 2);  // Rotate around the center
        g2d.rotate(Math.toRadians(rotationAngle));  // Apply rotation
        g2d.translate(-finalImage.getWidth() / 2, -finalImage.getHeight() / 2);  // Translate back
        g2d.scale(zoomLevel, zoomLevel);  // Apply zoom

        // Apply brightness if applicable
        if (brightnessValue != 0) {
            // Apply brightness transformation to the image
            BufferedImage brightImage = new BufferedImage(finalImage.getWidth(), 
                    finalImage.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < finalImage.getWidth(); i++) {
                for (int j = 0; j < finalImage.getHeight(); j++) {
                    int pixel = finalImage.getRGB(i, j);
                    Color color = new Color(pixel, true);
                    int red = (int) (color.getRed() + brightnessValue);
                    int green = (int) (color.getGreen() + brightnessValue);
                    int blue = (int) (color.getBlue() + brightnessValue);
                    red = Math.min(Math.max(red, 0), 255);
                    green = Math.min(Math.max(green, 0), 255);
                    blue = Math.min(Math.max(blue, 0), 255);
                    brightImage.setRGB(i, j, new Color(red, green, blue, color.getAlpha()).getRGB());
                }
            }
            g2d.drawImage(brightImage, 0, 0, null);  // Draw the brightened image
        } else {
            // No brightness adjustment, just draw the image
            g2d.drawImage(finalImage, 0, 0, null);
        }

        g2d.dispose();  // Dispose of the graphics context

        // Open the Save dialog to choose where to save the image
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Image");
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            String filePath = file.getAbsolutePath();
            if (!filePath.endsWith(".png") && !filePath.endsWith(".jpg")) {
                file = new File(filePath + ".png");
            }
            try {
                // Save the final image (which includes zoom, rotation, brightness, and optional cropping)
                ImageIO.write(savedImage, "PNG", file);
                JOptionPane.showMessageDialog(this, "Image saved successfully!");
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Error saving image", "Error", JOptionPane.ERROR_MESSAGE);
            }}}
      
// MAIN 
    public static void main(String[] args) {
        JWindow splashScreen = new JWindow();
        splashScreen.setSize(314, 394); // Adjust size as needed
        splashScreen.setLocationRelativeTo(null); // Center the splash screen
        // Load the splash image
        try {
            Image splashImage = ImageIO.read
        (new File("C:\\Users\\CZ 3\\Documents\\NetBeansProjects\\TASK01\\src"
                + "\\resources\\splash.jpg")); // Replace with your image path
            splashScreen.add(new JLabel(new ImageIcon(splashImage)));
        } catch (IOException e) {
            System.out.println("Error loading splash image: " + e.getMessage());
            return;
        }
        // Show the splash screen
        splashScreen.setVisible(true);
        // Wait for 3 seconds
        Timer timer = new Timer(3000, e -> {
            splashScreen.dispose(); // Close the splash screen
            SwingUtilities.invokeLater(() -> {
                // Open the main application
                FullSizeImageFrame mainFrame = new FullSizeImageFrame();
                mainFrame.setVisible(true);
            });
        });
        timer.setRepeats(false);
        timer.start();
    }
}

