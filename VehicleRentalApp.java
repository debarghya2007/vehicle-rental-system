import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.Timer;

public class VehicleRentalApp extends JFrame {

    // ── Palette ──────────────────────────────────────────────────────────────
    static final Color BG        = new Color(8, 12, 20);
    static final Color SURFACE   = new Color(13, 18, 32);
    static final Color SURFACE2  = new Color(20, 28, 48);
    static final Color SURFACE3  = new Color(26, 36, 58);
    static final Color ACCENT    = new Color(249, 115, 22);
    static final Color ACCENT2   = new Color(251, 146, 60);
    static final Color BLUE      = new Color(56, 189, 248);
    static final Color GREEN     = new Color(34, 197, 94);
    static final Color RED       = new Color(239, 68, 68);
    static final Color YELLOW    = new Color(234, 179, 8);
    static final Color TEXT      = new Color(226, 232, 240);
    static final Color TEXT2     = new Color(148, 163, 184);
    static final Color TEXT3     = new Color(71, 85, 105);
    static final Color BORDER    = new Color(30, 45, 69);

    // ── Data ─────────────────────────────────────────────────────────────────
    static class Vehicle {
        String id, name, type, icon;
        double pricePerHour;
        boolean available;
        String bookedBy;
        long bookedUntil; // epoch millis
        int totalBookings;
        String location;
        String fuel;
        int seats;

        Vehicle(String id, String name, String type, String icon,
                double pricePerHour, String location, String fuel, int seats) {
            this.id = id; this.name = name; this.type = type; this.icon = icon;
            this.pricePerHour = pricePerHour; this.available = true;
            this.totalBookings = (int)(Math.random()*40)+5;
            this.location = location; this.fuel = fuel; this.seats = seats;
        }
    }

    static class Booking {
        String bookingId, vehicleId, vehicleName, customerName, phone;
        long startTime, endTime;
        double totalCost;
        int hours;

        Booking(String bookingId, String vehicleId, String vehicleName,
                String customerName, String phone, long startTime, int hours, double rate) {
            this.bookingId = bookingId; this.vehicleId = vehicleId;
            this.vehicleName = vehicleName; this.customerName = customerName;
            this.phone = phone; this.startTime = startTime;
            this.hours = hours;
            this.endTime = startTime + hours * 3600_000L;
            this.totalCost = hours * rate;
        }
    }

    List<Vehicle> vehicles = new ArrayList<>();
    List<Booking> bookings = new ArrayList<>();
    String selectedFilter = "All";
    JPanel contentPanel;
    CardLayout cardLayout;
    JLabel clockLabel;
    JLabel statsAvail, statsBooked, statsRevenue;
    DefaultTableModel bookingTableModel;
    JPanel vehicleGrid;
    String currentView = "Dashboard";

    public VehicleRentalApp() {
        initData();
        setTitle("DRIVEX — Premium Vehicle Rentals");
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 700));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setBackground(BG);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildMain(), BorderLayout.CENTER);
        setContentPane(root);

        // Live clock
        new Timer().scheduleAtFixedRate(new TimerTask() {
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    clockLabel.setText(new SimpleDateFormat("HH:mm:ss  |  dd MMM yyyy").format(new Date()));
                    refreshStats();
                    checkExpiredBookings();
                });
            }
        }, 0, 1000);

        setVisible(true);
    }

    void initData() {
        vehicles.add(new Vehicle("DRX-001","Tesla Model 3","Car","🚗",850,"Mumbai Central","Electric",5));
        vehicles.add(new Vehicle("DRX-002","Royal Enfield Bullet","Bike","🏍",250,"Andheri West","Petrol",2));
        vehicles.add(new Vehicle("DRX-003","Toyota Innova","SUV","🚙",1200,"Bandra","Petrol",7));
        vehicles.add(new Vehicle("DRX-004","Honda Activa","Scooter","🛵",120,"Dadar","Petrol",2));
        vehicles.add(new Vehicle("DRX-005","Mercedes GLA","Luxury","🏎",2500,"Juhu","Petrol",5));
        vehicles.add(new Vehicle("DRX-006","Tata Ace Mini Truck","Truck","🚚",600,"Kurla","Diesel",2));
        vehicles.add(new Vehicle("DRX-007","Yamaha R15","Bike","🏍",350,"Powai","Petrol",2));
        vehicles.add(new Vehicle("DRX-008","Maruti Swift","Car","🚗",450,"Thane","Petrol",5));
        vehicles.add(new Vehicle("DRX-009","Audi Q7","Luxury","🏎",3200,"Colaba","Petrol",7));
        vehicles.add(new Vehicle("DRX-010","Electric Bicycle","Cycle","🚲",80,"Worli","Electric",1));
        vehicles.add(new Vehicle("DRX-011","Chevrolet Traveller","Van","🚐",900,"Borivali","Diesel",12));
        vehicles.add(new Vehicle("DRX-012","KTM Duke 390","Bike","🏍",400,"Malad","Petrol",2));

        // Pre-book a few
        fakeBook(0, "Rahul Sharma", "9876543210", 3);
        fakeBook(2, "Priya Mehta",  "9123456789", 5);
        fakeBook(4, "Vikram Singh", "9001234567", 2);
    }

    void fakeBook(int idx, String name, String phone, int hours) {
        Vehicle v = vehicles.get(idx);
        v.available = false;
        v.bookedBy = name;
        v.bookedUntil = System.currentTimeMillis() + hours * 3600_000L;
        String bid = "BK" + String.format("%04d", (int)(Math.random()*9000)+1000);
        bookings.add(new Booking(bid, v.id, v.name, name, phone,
                System.currentTimeMillis(), hours, v.pricePerHour));
        v.totalBookings++;
    }

    // ── SIDEBAR ───────────────────────────────────────────────────────────────
    JPanel buildSidebar() {
        JPanel side = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(SURFACE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(BORDER);
                g2.drawLine(getWidth()-1, 0, getWidth()-1, getHeight());
                g2.dispose();
            }
        };
        side.setLayout(new BorderLayout());
        side.setPreferredSize(new Dimension(230, 0));
        side.setOpaque(false);

        // Logo
        JPanel logoPanel = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setColor(SURFACE);
                g2.fillRect(0,0,getWidth(),getHeight());
                g2.setColor(BORDER);
                g2.drawLine(0,getHeight()-1,getWidth(),getHeight()-1);
                // Glow
                g2.setPaint(new RadialGradientPaint(60,40,60,new float[]{0f,1f},
                    new Color[]{new Color(249,115,22,40),new Color(249,115,22,0)}));
                g2.fillRect(0,0,getWidth(),getHeight());
                g2.dispose();
            }
        };
        logoPanel.setPreferredSize(new Dimension(230, 80));
        logoPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 20, 18));
        logoPanel.setOpaque(false);

        JLabel logo = new JLabel("DRIVEX");
        logo.setFont(new Font("Impact", Font.BOLD, 30));
        logo.setForeground(ACCENT);
        JLabel tagline = new JLabel(" Premium Rentals");
        tagline.setFont(new Font("Arial", Font.PLAIN, 10));
        tagline.setForeground(TEXT3);
        JPanel logoVert = new JPanel(new GridLayout(2,1,0,-4));
        logoVert.setOpaque(false);
        logoVert.add(logo); logoVert.add(tagline);
        JLabel carIcon = new JLabel("🚗");
        carIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        logoPanel.add(carIcon); logoPanel.add(logoVert);

        // Nav items
        String[][] navItems = {
            {"🏠","Dashboard"},{"🚘","Fleet"},{"📋","Bookings"},{"📊","Analytics"},{"⚙","Settings"}
        };
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        navPanel.setBorder(new EmptyBorder(16,10,16,10));

        ButtonGroup navGroup = new ButtonGroup();
        for (String[] item : navItems) {
            JButton btn = buildNavBtn(item[0], item[1]);
            navPanel.add(btn);
            navPanel.add(Box.createVerticalStrut(4));
            navGroup.add(btn);
            if (item[1].equals("Dashboard")) btn.setSelected(true);
            btn.addActionListener(e -> switchView(item[1], btn));
        }

        // Footer
        JPanel footer = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setColor(SURFACE);
                g2.fillRect(0,0,getWidth(),getHeight());
                g2.setColor(BORDER);
                g2.drawLine(0,0,getWidth(),0);
                g2.dispose();
            }
        };
        footer.setLayout(new FlowLayout(FlowLayout.LEFT, 14, 14));
        footer.setPreferredSize(new Dimension(230, 60));
        footer.setOpaque(false);

        JPanel avatar = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0,0,ACCENT,getWidth(),getHeight(),new Color(194,65,12));
                g2.setPaint(gp); g2.fillOval(0,0,36,36);
                g2.setColor(Color.WHITE); g2.setFont(new Font("Arial",Font.BOLD,14));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("A",18-fm.stringWidth("A")/2,18+fm.getAscent()/2-2);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(36,36));
        avatar.setOpaque(false);
        JPanel adminInfo = new JPanel(new GridLayout(2,1));
        adminInfo.setOpaque(false);
        JLabel adminName = new JLabel("Admin"); adminName.setForeground(TEXT); adminName.setFont(new Font("Arial",Font.BOLD,12));
        JLabel adminRole = new JLabel("Fleet Manager"); adminRole.setForeground(TEXT3); adminRole.setFont(new Font("Arial",Font.PLAIN,10));
        adminInfo.add(adminName); adminInfo.add(adminRole);
        footer.add(avatar); footer.add(adminInfo);

        side.add(logoPanel, BorderLayout.NORTH);
        side.add(navPanel, BorderLayout.CENTER);
        side.add(footer, BorderLayout.SOUTH);
        return side;
    }

    JButton buildNavBtn(String icon, String label) {
        JButton btn = new JButton(icon + "  " + label) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                if (isSelected()) {
                    g2.setColor(new Color(249,115,22,40));
                    g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                    g2.setColor(new Color(249,115,22,120));
                    g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,10,10);
                    g2.setColor(ACCENT);
                    g2.fillRoundRect(0,8,4,getHeight()-16,4,4);
                } else if (getModel().isRollover()) {
                    g2.setColor(SURFACE3);
                    g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                }
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        btn.setForeground(TEXT2);
        btn.setBorderPainted(false); btn.setContentAreaFilled(false);
        btn.setFocusPainted(false); btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(210, 42));
        btn.setPreferredSize(new Dimension(210, 42));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(0,16,0,0));
        btn.addChangeListener(e -> {
            if (btn.isSelected()) btn.setForeground(ACCENT);
            else btn.setForeground(TEXT2);
        });
        return btn;
    }

    // ── MAIN AREA ────────────────────────────────────────────────────────────
    JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);

        // Topbar
        JPanel topbar = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setColor(new Color(8,12,20,220));
                g2.fillRect(0,0,getWidth(),getHeight());
                g2.setColor(BORDER);
                g2.drawLine(0,getHeight()-1,getWidth(),getHeight()-1);
                g2.dispose();
            }
        };
        topbar.setLayout(new BorderLayout());
        topbar.setPreferredSize(new Dimension(0,64));
        topbar.setBorder(new EmptyBorder(0,24,0,24));
        topbar.setOpaque(false);

        JLabel pageTitle = new JLabel("Fleet Dashboard");
        pageTitle.setFont(new Font("Impact", Font.PLAIN, 22));
        pageTitle.setForeground(TEXT);

        clockLabel = new JLabel();
        clockLabel.setFont(new Font("Consolas", Font.PLAIN, 13));
        clockLabel.setForeground(TEXT2);

        JButton addBtn = buildAccentBtn("+ New Booking");
        addBtn.addActionListener(e -> showBookingDialog(null));

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        topRight.setOpaque(false);
        topRight.add(clockLabel);
        topRight.add(addBtn);

        topbar.add(pageTitle, BorderLayout.WEST);
        topbar.add(topRight, BorderLayout.EAST);

        // Cards panel (switcher)
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(BG);
        contentPanel.add(buildDashboard(), "Dashboard");
        contentPanel.add(buildFleet(), "Fleet");
        contentPanel.add(buildBookings(), "Bookings");
        contentPanel.add(buildAnalytics(), "Analytics");
        contentPanel.add(buildSettings(), "Settings");

        main.add(topbar, BorderLayout.NORTH);
        main.add(contentPanel, BorderLayout.CENTER);
        return main;
    }

    // ── DASHBOARD ────────────────────────────────────────────────────────────
    JPanel buildDashboard() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(24,24,24,24));

        // Stat cards row
        JPanel statsRow = new JPanel(new GridLayout(1,4,14,0));
        statsRow.setOpaque(false);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        long totalRevenue = bookings.stream().mapToLong(b -> (long)b.totalCost).sum();
        int avail = (int) vehicles.stream().filter(v->v.available).count();
        int booked = vehicles.size() - avail;

        statsAvail   = new JLabel(String.valueOf(avail));
        statsBooked  = new JLabel(String.valueOf(booked));
        statsRevenue = new JLabel("₹"+totalRevenue);

        statsRow.add(buildStatCard("🚗 Available", statsAvail, GREEN, "Ready to rent"));
        statsRow.add(buildStatCard("🔴 On Rent", statsBooked, ACCENT, "Currently booked"));
        statsRow.add(buildStatCard("📋 Total Fleet", new JLabel(String.valueOf(vehicles.size())), BLUE, "Vehicles registered"));
        statsRow.add(buildStatCard("💰 Revenue", statsRevenue, YELLOW, "Total earned today"));

        // Middle section: Vehicle grid + live bookings
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setOpaque(false); split.setBorder(null);
        split.setDividerSize(8); split.setDividerLocation(700);
        split.setBackground(BG);

        // Vehicle cards
        JPanel leftPanel = new JPanel(new BorderLayout(0,12));
        leftPanel.setOpaque(false);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));
        filterRow.setOpaque(false);
        JLabel filterLbl = new JLabel("Filter: ");
        filterLbl.setForeground(TEXT2); filterLbl.setFont(new Font("Arial",Font.PLAIN,12));
        filterRow.add(filterLbl);
        for (String f : new String[]{"All","Car","Bike","SUV","Scooter","Luxury","Truck","Van","Cycle"}) {
            JButton fb = buildFilterBtn(f);
            fb.addActionListener(e -> { selectedFilter = f; refreshVehicleGrid(); });
            filterRow.add(fb);
        }

        vehicleGrid = new JPanel(new GridLayout(0,2,12,12));
        vehicleGrid.setOpaque(false);
        refreshVehicleGrid();

        JScrollPane vScroll = new JScrollPane(vehicleGrid);
        vScroll.setBorder(null); vScroll.setOpaque(false);
        vScroll.getViewport().setOpaque(false);
        vScroll.getVerticalScrollBar().setUnitIncrement(16);
        styleScrollBar(vScroll);

        JLabel vTitle = new JLabel("Vehicle Fleet");
        vTitle.setFont(new Font("Impact",Font.PLAIN,18)); vTitle.setForeground(TEXT);

        leftPanel.add(vTitle, BorderLayout.NORTH);
        leftPanel.add(filterRow, BorderLayout.CENTER);
        leftPanel.add(vScroll, BorderLayout.SOUTH);

        // Tweak layout
        JPanel leftWrap = new JPanel(new BorderLayout(0,10));
        leftWrap.setOpaque(false);
        leftWrap.add(vTitle, BorderLayout.NORTH);
        leftWrap.add(filterRow, BorderLayout.CENTER);
        leftWrap.add(vScroll, BorderLayout.SOUTH);

        // Live bookings panel
        JPanel rightPanel = buildLiveBookingsPanel();

        split.setLeftComponent(leftWrap);
        split.setRightComponent(rightPanel);

        JPanel body = new JPanel(new BorderLayout(0,18));
        body.setOpaque(false);
        body.add(statsRow, BorderLayout.NORTH);
        body.add(split, BorderLayout.CENTER);

        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    JPanel buildStatCard(String title, JLabel valueLabel, Color accent, String sub) {
        JPanel card = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
                GradientPaint gp = new GradientPaint(0,0,new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),20),
                    getWidth(),getHeight(),new Color(0,0,0,0));
                g2.setPaint(gp); g2.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
                g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),80));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);
                // left accent bar
                g2.setColor(accent);
                g2.fillRoundRect(0,20,4,getHeight()-40,4,4);
                g2.dispose();
            }
        };
        card.setLayout(new BorderLayout(0,4));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16,20,16,16));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI Emoji",Font.PLAIN,12));
        titleLbl.setForeground(TEXT2);

        valueLabel.setFont(new Font("Impact",Font.PLAIN,30));
        valueLabel.setForeground(accent);

        JLabel subLbl = new JLabel(sub);
        subLbl.setFont(new Font("Arial",Font.PLAIN,11));
        subLbl.setForeground(TEXT3);

        JPanel inner = new JPanel(new GridLayout(3,1,0,2));
        inner.setOpaque(false);
        inner.add(titleLbl); inner.add(valueLabel); inner.add(subLbl);
        card.add(inner, BorderLayout.CENTER);
        return card;
    }

    void refreshVehicleGrid() {
        vehicleGrid.removeAll();
        for (Vehicle v : vehicles) {
            if (!selectedFilter.equals("All") && !v.type.equals(selectedFilter)) continue;
            vehicleGrid.add(buildVehicleCard(v));
        }
        vehicleGrid.revalidate(); vehicleGrid.repaint();
    }

    JPanel buildVehicleCard(Vehicle v) {
        JPanel card = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
                Color accent = v.available ? GREEN : RED;
                if (getModel()!=null) {
                    // hover glow
                }
                g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),30));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,14,14);
                g2.dispose();
            }
            // Allow getModel via AbstractButton trick — just override manually
            private ButtonModel model;
            ButtonModel getModel() { return null; }
        };
        card.setLayout(new BorderLayout(0,6));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12,14,12,14));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel iconLbl = new JLabel(v.icon);
        iconLbl.setFont(new Font("Segoe UI Emoji",Font.PLAIN,26));
        JLabel idLbl = new JLabel(v.id);
        idLbl.setFont(new Font("Consolas",Font.BOLD,11));
        idLbl.setForeground(ACCENT);
        header.add(iconLbl, BorderLayout.WEST);
        header.add(idLbl, BorderLayout.EAST);

        JLabel nameLbl = new JLabel(v.name);
        nameLbl.setFont(new Font("Arial",Font.BOLD,13));
        nameLbl.setForeground(TEXT);

        JPanel details = new JPanel(new GridLayout(2,2,4,2));
        details.setOpaque(false);
        details.add(detailChip("⛽ "+v.fuel, TEXT2));
        details.add(detailChip("👥 "+v.seats+" seats", TEXT2));
        details.add(detailChip("📍 "+v.location, TEXT2));
        details.add(detailChip("🎯 "+v.totalBookings+" trips", TEXT2));

        JPanel priceRow = new JPanel(new BorderLayout());
        priceRow.setOpaque(false);
        JLabel price = new JLabel("₹"+String.format("%.0f",v.pricePerHour)+"/hr");
        price.setFont(new Font("Arial",Font.BOLD,15));
        price.setForeground(ACCENT);

        Color statusColor = v.available ? GREEN : RED;
        String statusText = v.available ? "● Available" : "● On Rent";
        JLabel status = new JLabel(statusText);
        status.setFont(new Font("Arial",Font.BOLD,11));
        status.setForeground(statusColor);
        priceRow.add(price, BorderLayout.WEST);
        priceRow.add(status, BorderLayout.EAST);

        JPanel btnRow = new JPanel(new BorderLayout(6,0));
        btnRow.setOpaque(false);

        if (v.available) {
            JButton rentBtn = buildSmallAccentBtn("Rent Now");
            rentBtn.addActionListener(e -> showBookingDialog(v));
            btnRow.add(rentBtn, BorderLayout.CENTER);
        } else {
            long remain = v.bookedUntil - System.currentTimeMillis();
            long mins = remain / 60000;
            String eta = mins > 60 ? (mins/60)+"h "+(mins%60)+"m" : mins+"m";
            JLabel eta2 = new JLabel("Free in ~"+eta);
            eta2.setFont(new Font("Arial",Font.PLAIN,11));
            eta2.setForeground(YELLOW);
            JButton cancelBtn = buildSmallDangerBtn("Return");
            cancelBtn.addActionListener(e -> returnVehicle(v));
            btnRow.add(eta2, BorderLayout.CENTER);
            btnRow.add(cancelBtn, BorderLayout.EAST);
        }

        card.add(header, BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0,4));
        mid.setOpaque(false);
        mid.add(nameLbl, BorderLayout.NORTH);
        mid.add(details, BorderLayout.CENTER);
        mid.add(priceRow, BorderLayout.SOUTH);
        card.add(mid, BorderLayout.CENTER);
        card.add(btnRow, BorderLayout.SOUTH);

        // Hover effect
        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(249,115,22,100),1,true),
                    new EmptyBorder(11,13,11,13)));
            }
            public void mouseExited(MouseEvent e) {
                card.setBorder(new EmptyBorder(12,14,12,14));
            }
        });
        return card;
    }

    JLabel detailChip(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI Emoji",Font.PLAIN,10));
        l.setForeground(color);
        return l;
    }

    JPanel buildLiveBookingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0,12));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0,12,0,0));

        JLabel title = new JLabel("Live Bookings");
        title.setFont(new Font("Impact",Font.PLAIN,18)); title.setForeground(TEXT);

        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);

        for (Booking b : bookings) {
            list.add(buildBookingCard(b));
            list.add(Box.createVerticalStrut(8));
        }

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null); scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        styleScrollBar(scroll);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    JPanel buildBookingCard(Booking b) {
        JPanel card = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE3);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),12,12);
                g2.setColor(BORDER);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,12,12);
                g2.dispose();
            }
        };
        card.setLayout(new BorderLayout(8,4));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10,12,10,12));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm");
        long remain = b.endTime - System.currentTimeMillis();
        long mins = Math.max(0, remain/60000);
        Color timerColor = mins < 30 ? RED : mins < 60 ? YELLOW : GREEN;

        JLabel vName = new JLabel(b.vehicleName);
        vName.setFont(new Font("Arial",Font.BOLD,12)); vName.setForeground(TEXT);
        JLabel bid = new JLabel("#"+b.bookingId);
        bid.setFont(new Font("Consolas",Font.BOLD,10)); bid.setForeground(ACCENT);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false); top.add(vName, BorderLayout.WEST); top.add(bid, BorderLayout.EAST);

        JLabel cust = new JLabel("👤 "+b.customerName+"   📱 "+b.phone);
        cust.setFont(new Font("Segoe UI Emoji",Font.PLAIN,10)); cust.setForeground(TEXT2);

        JLabel timeInfo = new JLabel("⏱ "+b.hours+"h   🕐 End: "+sdf.format(new Date(b.endTime)));
        timeInfo.setFont(new Font("Segoe UI Emoji",Font.PLAIN,10)); timeInfo.setForeground(TEXT2);

        JLabel timer = new JLabel("Free in: "+(mins>60?(mins/60)+"h "+(mins%60)+"m":mins+"m"));
        timer.setFont(new Font("Arial",Font.BOLD,11)); timer.setForeground(timerColor);
        JLabel cost = new JLabel("₹"+String.format("%.0f",b.totalCost));
        cost.setFont(new Font("Arial",Font.BOLD,12)); cost.setForeground(ACCENT);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false); bottom.add(timer, BorderLayout.WEST); bottom.add(cost, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);
        JPanel mid = new JPanel(new GridLayout(2,1,0,2));
        mid.setOpaque(false); mid.add(cust); mid.add(timeInfo);
        card.add(mid, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    // ── FLEET VIEW ───────────────────────────────────────────────────────────
    JPanel buildFleet() {
        JPanel panel = new JPanel(new BorderLayout(0,16));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(24,24,24,24));

        String[] cols = {"ID","Vehicle","Type","Fuel","Seats","Price/Hr","Status","Booked By","Free At","Trips"};
        Object[][] data = new Object[vehicles.size()][cols.length];
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM");
        for (int i=0;i<vehicles.size();i++) {
            Vehicle v = vehicles.get(i);
            data[i][0]=v.id; data[i][1]=v.icon+" "+v.name; data[i][2]=v.type;
            data[i][3]=v.fuel; data[i][4]=v.seats;
            data[i][5]="₹"+String.format("%.0f",v.pricePerHour);
            data[i][6]=v.available?"Available":"On Rent";
            data[i][7]=v.available?"-":v.bookedBy;
            data[i][8]=v.available?"-":sdf.format(new Date(v.bookedUntil));
            data[i][9]=v.totalBookings;
        }

        DefaultTableModel model = new DefaultTableModel(data,cols) { public boolean isCellEditable(int r,int c){return false;} };
        JTable table = new JTable(model);
        styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.setBackground(SURFACE);
        scroll.getViewport().setBackground(SURFACE);
        styleScrollBar(scroll);

        JLabel title = new JLabel("Complete Fleet Overview");
        title.setFont(new Font("Impact",Font.PLAIN,22)); title.setForeground(TEXT);

        JButton addVehicle = buildAccentBtn("+ Add Vehicle");
        addVehicle.addActionListener(e -> showAddVehicleDialog());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(addVehicle, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // ── BOOKINGS VIEW ────────────────────────────────────────────────────────
    JPanel buildBookings() {
        JPanel panel = new JPanel(new BorderLayout(0,16));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(24,24,24,24));

        String[] cols = {"Booking ID","Vehicle ID","Vehicle","Customer","Phone","Start","Hours","End","Total Cost","Status"};
        bookingTableModel = new DefaultTableModel(cols,0) { public boolean isCellEditable(int r,int c){return false;} };
        refreshBookingTable();

        JTable table = new JTable(bookingTableModel);
        styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(SURFACE);
        styleScrollBar(scroll);

        JLabel title = new JLabel("All Bookings");
        title.setFont(new Font("Impact",Font.PLAIN,22)); title.setForeground(TEXT);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    void refreshBookingTable() {
        if (bookingTableModel == null) return;
        bookingTableModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM");
        for (Booking b : bookings) {
            boolean active = b.endTime > System.currentTimeMillis();
            bookingTableModel.addRow(new Object[]{
                b.bookingId, b.vehicleId, b.vehicleName, b.customerName, b.phone,
                sdf.format(new Date(b.startTime)), b.hours+"h",
                sdf.format(new Date(b.endTime)),
                "₹"+String.format("%.0f",b.totalCost),
                active ? "Active" : "Completed"
            });
        }
    }

    // ── ANALYTICS VIEW ───────────────────────────────────────────────────────
    JPanel buildAnalytics() {
        JPanel panel = new JPanel(new BorderLayout(0,20));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(24,24,24,24));

        JLabel title = new JLabel("Analytics & Insights");
        title.setFont(new Font("Impact",Font.PLAIN,22)); title.setForeground(TEXT);

        // Type distribution
        Map<String,Long> typeCounts = new LinkedHashMap<>();
        for (Vehicle v : vehicles) typeCounts.merge(v.type,1L,Long::sum);

        JPanel charts = new JPanel(new GridLayout(1,2,16,0));
        charts.setOpaque(false);
        charts.add(buildBarChart("Fleet by Type", typeCounts));
        charts.add(buildPopularityChart());

        // Revenue summary
        JPanel revPanel = buildRevenuePanel();

        panel.add(title, BorderLayout.NORTH);
        panel.add(charts, BorderLayout.CENTER);
        panel.add(revPanel, BorderLayout.SOUTH);
        return panel;
    }

    JPanel buildBarChart(String heading, Map<String,Long> data) {
        JPanel panel = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
                g2.setColor(BORDER);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);

                int pad = 40, top=50;
                int chartW = getWidth()-pad*2, chartH = getHeight()-top-60;
                long max = data.values().stream().max(Long::compare).orElse(1L);
                Color[] colors = {ACCENT,BLUE,GREEN,YELLOW,RED,ACCENT2,new Color(168,85,247),new Color(20,184,166)};

                g2.setColor(TEXT2);
                g2.setFont(new Font("Arial",Font.BOLD,13));
                g2.drawString(heading, pad, 30);

                String[] keys = data.keySet().toArray(new String[0]);
                int barW = Math.min(50, chartW/keys.length - 10);
                int gap = (chartW - barW*keys.length) / (keys.length+1);
                for (int i=0;i<keys.length;i++) {
                    int barH = (int)((double)data.get(keys[i])/max * chartH);
                    int x = pad + gap + i*(barW+gap);
                    int y = top + chartH - barH;
                    Color c = colors[i%colors.length];
                    GradientPaint gp = new GradientPaint(x,y,c,x,top+chartH,new Color(c.getRed(),c.getGreen(),c.getBlue(),60));
                    g2.setPaint(gp);
                    g2.fillRoundRect(x,y,barW,barH,6,6);
                    g2.setColor(TEXT3);
                    g2.setFont(new Font("Arial",Font.PLAIN,9));
                    g2.drawString(keys[i], x+barW/2-g2.getFontMetrics().stringWidth(keys[i])/2, top+chartH+14);
                    g2.setColor(TEXT);
                    g2.setFont(new Font("Arial",Font.BOLD,11));
                    g2.drawString(String.valueOf(data.get(keys[i])), x+barW/2-5, y-4);
                }
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(0,280));
        return panel;
    }

    JPanel buildPopularityChart() {
        JPanel panel = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
                g2.setColor(BORDER);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);

                g2.setColor(TEXT2);
                g2.setFont(new Font("Arial",Font.BOLD,13));
                g2.drawString("Top Vehicles by Trips", 20, 30);

                List<Vehicle> sorted = new ArrayList<>(vehicles);
                sorted.sort((a,b2) -> b2.totalBookings - a.totalBookings);
                int top5 = Math.min(5, sorted.size());
                int maxTrips = sorted.get(0).totalBookings;
                Color[] colors = {ACCENT,BLUE,GREEN,YELLOW,RED};

                for (int i=0;i<top5;i++) {
                    Vehicle v = sorted.get(i);
                    int y = 55 + i*44;
                    int barW = (int)((double)v.totalBookings/maxTrips * (getWidth()-160));
                    g2.setColor(TEXT2);
                    g2.setFont(new Font("Segoe UI Emoji",Font.PLAIN,11));
                    g2.drawString(v.icon+" "+v.name.substring(0,Math.min(v.name.length(),14)), 14, y+14);
                    Color c = colors[i];
                    GradientPaint gp = new GradientPaint(130,y,c,130+barW,y,new Color(c.getRed(),c.getGreen(),c.getBlue(),60));
                    g2.setPaint(gp);
                    g2.fillRoundRect(130,y,barW,20,10,10);
                    g2.setColor(TEXT);
                    g2.setFont(new Font("Arial",Font.BOLD,10));
                    g2.drawString(v.totalBookings+" trips", 130+barW+6, y+14);
                }
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        return panel;
    }

    JPanel buildRevenuePanel() {
        JPanel panel = new JPanel(new GridLayout(1,4,14,0));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,80));

        double totalRev = bookings.stream().mapToDouble(b->b.totalCost).sum();
        long activeCount = bookings.stream().filter(b->b.endTime>System.currentTimeMillis()).count();
        double avgHours = bookings.isEmpty()?0:bookings.stream().mapToInt(b->b.hours).average().orElse(0);
        double avgCost = bookings.isEmpty()?0:totalRev/bookings.size();

        panel.add(buildMiniStat("Total Revenue", "₹"+String.format("%.0f",totalRev), ACCENT));
        panel.add(buildMiniStat("Active Bookings", String.valueOf(activeCount), GREEN));
        panel.add(buildMiniStat("Avg Rental Hours", String.format("%.1f",avgHours)+"h", BLUE));
        panel.add(buildMiniStat("Avg Booking Value", "₹"+String.format("%.0f",avgCost), YELLOW));
        return panel;
    }

    JPanel buildMiniStat(String label, String val, Color c) {
        JPanel p = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),12,12);
                g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),50));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,12,12);
                g2.dispose();
            }
        };
        p.setLayout(new BorderLayout()); p.setOpaque(false);
        p.setBorder(new EmptyBorder(12,16,12,16));
        JLabel lbl = new JLabel(label); lbl.setForeground(TEXT2); lbl.setFont(new Font("Arial",Font.PLAIN,11));
        JLabel v2 = new JLabel(val); v2.setForeground(c); v2.setFont(new Font("Impact",Font.PLAIN,22));
        p.add(lbl, BorderLayout.NORTH); p.add(v2, BorderLayout.CENTER);
        return p;
    }

    // ── SETTINGS VIEW ────────────────────────────────────────────────────────
    JPanel buildSettings() {
        JPanel panel = new JPanel(new BorderLayout(0,20));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(24,24,24,24));

        JLabel title = new JLabel("Settings");
        title.setFont(new Font("Impact",Font.PLAIN,22)); title.setForeground(TEXT);

        JPanel grid = new JPanel(new GridLayout(0,2,16,16));
        grid.setOpaque(false);

        grid.add(buildSettingCard("🏢 Company Name", "DRIVEX Fleet Services"));
        grid.add(buildSettingCard("💳 GST Rate", "18%"));
        grid.add(buildSettingCard("⏰ Min Rental Hours", "1 Hour"));
        grid.add(buildSettingCard("📍 HQ Location", "Mumbai, Maharashtra"));
        grid.add(buildSettingCard("📞 Support Number", "+91-98765-43210"));
        grid.add(buildSettingCard("📧 Email", "support@drivex.in"));

        JPanel body = new JPanel(new BorderLayout(0,16));
        body.setOpaque(false);
        body.add(title, BorderLayout.NORTH);
        body.add(grid, BorderLayout.CENTER);

        JLabel note = new JLabel("  ⓘ  Contact your system administrator to modify settings.");
        note.setForeground(TEXT3); note.setFont(new Font("Arial",Font.PLAIN,11));
        body.add(note, BorderLayout.SOUTH);

        panel.add(body, BorderLayout.NORTH);
        return panel;
    }

    JPanel buildSettingCard(String key, String value) {
        JPanel p = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),12,12);
                g2.setColor(BORDER);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,12,12);
                g2.dispose();
            }
        };
        p.setLayout(new BorderLayout(0,4)); p.setOpaque(false);
        p.setBorder(new EmptyBorder(14,16,14,16));
        JLabel k = new JLabel(key); k.setForeground(TEXT2); k.setFont(new Font("Segoe UI Emoji",Font.PLAIN,12));
        JLabel v2 = new JLabel(value); v2.setForeground(TEXT); v2.setFont(new Font("Arial",Font.BOLD,14));
        p.add(k, BorderLayout.NORTH); p.add(v2, BorderLayout.CENTER);
        return p;
    }

    // ── BOOKING DIALOG ───────────────────────────────────────────────────────
    void showBookingDialog(Vehicle preSelected) {
        JDialog dialog = new JDialog(this, "New Booking", true);
        dialog.setSize(480, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout()) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),18,18);
                g2.setColor(BORDER);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,18,18);
                g2.dispose();
            }
        };
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24,28,24,28));

        // Title
        JLabel title = new JLabel("🚗  New Rental Booking");
        title.setFont(new Font("Impact",Font.PLAIN,24)); title.setForeground(ACCENT);

        // Vehicle selector
        JLabel vLbl = label("Select Vehicle");
        List<Vehicle> avail = new ArrayList<>();
        for (Vehicle v : vehicles) if (v.available) avail.add(v);
        String[] vNames = avail.stream().map(v->v.id+" — "+v.name+" (₹"+String.format("%.0f",v.pricePerHour)+"/hr)").toArray(String[]::new);
        JComboBox<String> vehicleBox = styledCombo(vNames);

        if (preSelected != null) {
            for (int i=0;i<avail.size();i++) {
                if (avail.get(i).id.equals(preSelected.id)) { vehicleBox.setSelectedIndex(i); break; }
            }
        }

        // Customer
        JLabel cLbl = label("Customer Name");
        JTextField custField = styledField("Enter full name");

        JLabel pLbl = label("Phone Number");
        JTextField phoneField = styledField("+91 XXXXXXXXXX");

        // Hours
        JLabel hLbl = label("Rental Duration (Hours)");
        JSlider hourSlider = new JSlider(1, 72, 2);
        hourSlider.setOpaque(false); hourSlider.setForeground(ACCENT);
        hourSlider.setBackground(new Color(0,0,0,0));
        JLabel hourDisplay = new JLabel("2 Hours  —  ₹0");
        hourDisplay.setForeground(ACCENT); hourDisplay.setFont(new Font("Arial",Font.BOLD,14));

        Runnable updateCost = () -> {
            int idx = vehicleBox.getSelectedIndex();
            if (idx >= 0 && idx < avail.size()) {
                double cost = avail.get(idx).pricePerHour * hourSlider.getValue();
                hourDisplay.setText(hourSlider.getValue()+" Hours  —  ₹"+String.format("%.0f",cost));
            }
        };
        hourSlider.addChangeListener(e -> updateCost.run());
        vehicleBox.addActionListener(e -> updateCost.run());
        updateCost.run();

        // Buttons
        JButton confirmBtn = buildAccentBtn("✔  Confirm Booking");
        JButton cancelBtn = buildGhostBtn("Cancel");

        confirmBtn.addActionListener(e -> {
            String cname = custField.getText().trim();
            String phone = phoneField.getText().trim();
            int idx = vehicleBox.getSelectedIndex();
            if (cname.isEmpty() || phone.isEmpty()) {
                showToast("Please fill all fields!", RED); return;
            }
            if (idx < 0 || avail.isEmpty()) { showToast("No vehicle selected!", RED); return; }
            Vehicle v = avail.get(idx);
            int hours = hourSlider.getValue();
            String bid = "BK"+String.format("%04d",(int)(Math.random()*9000)+1000);
            Booking bk = new Booking(bid, v.id, v.name, cname, phone, System.currentTimeMillis(), hours, v.pricePerHour);
            bookings.add(bk);
            v.available = false; v.bookedBy = cname; v.bookedUntil = bk.endTime; v.totalBookings++;
            refreshVehicleGrid(); refreshStats(); refreshBookingTable();
            dialog.dispose();
            showToast("Booking "+bid+" confirmed for "+hours+" hours! ✔", GREEN);
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        JPanel form = new JPanel(new GridLayout(0,1,0,10));
        form.setOpaque(false);
        form.add(vLbl); form.add(vehicleBox);
        form.add(cLbl); form.add(custField);
        form.add(pLbl); form.add(phoneField);
        form.add(hLbl); form.add(hourSlider); form.add(hourDisplay);

        JPanel btnRow = new JPanel(new GridLayout(1,2,10,0));
        btnRow.setOpaque(false);
        btnRow.add(cancelBtn); btnRow.add(confirmBtn);

        root.add(title, BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0,16));
        mid.setOpaque(false);
        mid.add(form, BorderLayout.CENTER);
        mid.add(btnRow, BorderLayout.SOUTH);
        root.add(mid, BorderLayout.CENTER);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    // ── ADD VEHICLE DIALOG ───────────────────────────────────────────────────
    void showAddVehicleDialog() {
        JDialog dialog = new JDialog(this, "Add Vehicle", true);
        dialog.setSize(420,400); dialog.setLocationRelativeTo(this);
        dialog.setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout()) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setColor(SURFACE); g2.fillRoundRect(0,0,getWidth(),getHeight(),18,18);
                g2.setColor(BORDER); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,18,18);
                g2.dispose();
            }
        };
        root.setOpaque(false); root.setBorder(new EmptyBorder(22,26,22,26));

        JLabel title = new JLabel("➕  Add New Vehicle");
        title.setFont(new Font("Impact",Font.PLAIN,22)); title.setForeground(ACCENT);

        JTextField nameF = styledField("Vehicle Name");
        String[] types = {"Car","Bike","SUV","Scooter","Luxury","Truck","Van","Cycle"};
        JComboBox<String> typeBox = styledCombo(types);
        JTextField priceF = styledField("Price per Hour (₹)");
        JTextField locF = styledField("Location");
        String[] fuels = {"Petrol","Diesel","Electric","CNG"};
        JComboBox<String> fuelBox = styledCombo(fuels);

        JButton add = buildAccentBtn("Add Vehicle");
        JButton cancel = buildGhostBtn("Cancel");
        cancel.addActionListener(e -> dialog.dispose());

        add.addActionListener(e -> {
            String name = nameF.getText().trim();
            String price = priceF.getText().trim();
            String loc = locF.getText().trim();
            if (name.isEmpty()||price.isEmpty()||loc.isEmpty()) {
                showToast("Fill all fields!", RED); return;
            }
            try {
                double p = Double.parseDouble(price);
                String id = "DRX-"+String.format("%03d", vehicles.size()+1);
                String type = (String)typeBox.getSelectedItem();
                String fuel = (String)fuelBox.getSelectedItem();
                String icon = type.equals("Car")?"🚗":type.equals("Bike")?"🏍":type.equals("SUV")?"🚙":
                    type.equals("Scooter")?"🛵":type.equals("Luxury")?"🏎":type.equals("Truck")?"🚚":
                    type.equals("Van")?"🚐":"🚲";
                vehicles.add(new Vehicle(id,name,type,icon,p,loc,fuel,4));
                refreshVehicleGrid(); refreshStats();
                dialog.dispose();
                showToast("Vehicle "+id+" added! ✔", GREEN);
            } catch(NumberFormatException ex) { showToast("Invalid price!", RED); }
        });

        JPanel form = new JPanel(new GridLayout(0,1,0,8)); form.setOpaque(false);
        form.add(label("Vehicle Name")); form.add(nameF);
        form.add(label("Type")); form.add(typeBox);
        form.add(label("Price/Hr (₹)")); form.add(priceF);
        form.add(label("Fuel")); form.add(fuelBox);
        form.add(label("Location")); form.add(locF);

        JPanel btnRow = new JPanel(new GridLayout(1,2,10,0)); btnRow.setOpaque(false);
        btnRow.add(cancel); btnRow.add(add);

        root.add(title, BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout(0,14)); mid.setOpaque(false);
        mid.add(form, BorderLayout.CENTER); mid.add(btnRow, BorderLayout.SOUTH);
        root.add(mid, BorderLayout.CENTER);
        dialog.setContentPane(root); dialog.setVisible(true);
    }

    // ── HELPERS ──────────────────────────────────────────────────────────────
    void returnVehicle(Vehicle v) {
        int res = JOptionPane.showConfirmDialog(this,
            "Mark "+v.name+" ("+v.id+") as returned?", "Return Vehicle",
            JOptionPane.YES_NO_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            v.available = true; v.bookedBy = null; v.bookedUntil = 0;
            refreshVehicleGrid(); refreshStats(); refreshBookingTable();
            showToast(v.name+" returned and now available! ✔", GREEN);
        }
    }

    void checkExpiredBookings() {
        long now = System.currentTimeMillis();
        for (Vehicle v : vehicles) {
            if (!v.available && v.bookedUntil > 0 && v.bookedUntil < now) {
                v.available = true; v.bookedBy = null; v.bookedUntil = 0;
                refreshVehicleGrid(); refreshStats(); refreshBookingTable();
            }
        }
    }

    void refreshStats() {
        int avail = (int)vehicles.stream().filter(v->v.available).count();
        int booked = vehicles.size() - avail;
        long rev = (long)bookings.stream().mapToDouble(b->b.totalCost).sum();
        if (statsAvail!=null) statsAvail.setText(String.valueOf(avail));
        if (statsBooked!=null) statsBooked.setText(String.valueOf(booked));
        if (statsRevenue!=null) statsRevenue.setText("₹"+rev);
    }

    void switchView(String view, JButton btn) {
        currentView = view;
        cardLayout.show(contentPanel, view);
        btn.setSelected(true);
    }

    void showToast(String msg, Color c) {
        JWindow toast = new JWindow(this);
        JPanel p = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE2); g2.fillRoundRect(0,0,getWidth(),getHeight(),12,12);
                g2.setColor(c); g2.setStroke(new BasicStroke(2));
                g2.drawRoundRect(1,1,getWidth()-2,getHeight()-2,12,12);
                g2.dispose();
            }
        };
        p.setBorder(new EmptyBorder(12,20,12,20));
        JLabel lbl = new JLabel(msg); lbl.setForeground(c);
        lbl.setFont(new Font("Segoe UI Emoji",Font.BOLD,13));
        p.add(lbl); toast.setContentPane(p);
        toast.pack();
        toast.setLocation(getX()+getWidth()/2-toast.getWidth()/2, getY()+getHeight()-100);
        toast.setVisible(true);
        new Timer().schedule(new TimerTask(){ public void run(){ SwingUtilities.invokeLater(toast::dispose); }},3000);
    }

    void styleTable(JTable t) {
        t.setBackground(SURFACE); t.setForeground(TEXT);
        t.setFont(new Font("Segoe UI Emoji",Font.PLAIN,12));
        t.setRowHeight(34); t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0,0));
        t.setSelectionBackground(SURFACE3); t.setSelectionForeground(ACCENT);
        t.getTableHeader().setBackground(SURFACE2);
        t.getTableHeader().setForeground(TEXT2);
        t.getTableHeader().setFont(new Font("Arial",Font.BOLD,12));
        t.getTableHeader().setBorder(BorderFactory.createLineBorder(BORDER));
        DefaultTableCellRenderer center = new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tbl,Object val,boolean sel,boolean foc,int r,int c) {
                Component comp = super.getTableCellRendererComponent(tbl,val,sel,foc,r,c);
                setHorizontalAlignment(LEFT);
                setBackground(r%2==0?SURFACE:SURFACE2);
                setForeground(TEXT);
                setBorder(new EmptyBorder(0,12,0,0));
                if (val!=null && val.toString().equals("Available")) setForeground(GREEN);
                else if (val!=null && val.toString().equals("On Rent")) setForeground(RED);
                else if (val!=null && val.toString().equals("Active")) setForeground(GREEN);
                else if (val!=null && val.toString().equals("Completed")) setForeground(TEXT2);
                return comp;
            }
        };
        for (int i=0;i<t.getColumnCount();i++) t.getColumnModel().getColumn(i).setCellRenderer(center);
    }

    void styleScrollBar(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            protected void configureScrollBarColors() { this.thumbColor = SURFACE3; this.trackColor = SURFACE2; }
            protected JButton createDecreaseButton(int o){return zeroBtn();}
            protected JButton createIncreaseButton(int o){return zeroBtn();}
            JButton zeroBtn(){JButton b=new JButton();b.setPreferredSize(new Dimension(0,0));return b;}
        });
    }

    JLabel label(String text) {
        JLabel l = new JLabel(text); l.setForeground(TEXT2); l.setFont(new Font("Arial",Font.BOLD,11));
        return l;
    }

    JTextField styledField(String placeholder) {
        JTextField f = new JTextField() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setColor(SURFACE3); g2.fillRoundRect(0,0,getWidth(),getHeight(),8,8);
                g2.setColor(hasFocus()?ACCENT:BORDER); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,8,8);
                g2.dispose(); super.paintComponent(g);
            }
        };
        f.setOpaque(false); f.setForeground(TEXT); f.setCaretColor(ACCENT);
        f.setFont(new Font("Arial",Font.PLAIN,13));
        f.setBorder(new EmptyBorder(8,12,8,12));
        f.setToolTipText(placeholder);
        return f;
    }

    JComboBox<String> styledCombo(String[] items) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setBackground(SURFACE3); box.setForeground(TEXT);
        box.setFont(new Font("Segoe UI Emoji",Font.PLAIN,12));
        box.setBorder(BorderFactory.createLineBorder(BORDER));
        return box;
    }

    JButton buildAccentBtn(String text) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = getModel().isRollover() ? ACCENT2 : ACCENT;
                g2.setColor(c); g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                super.paintComponent(g); g2.dispose();
            }
        };
        b.setFont(new Font("Arial",Font.BOLD,12)); b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9,18,9,18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    JButton buildSmallAccentBtn(String text) {
        JButton b = buildAccentBtn(text);
        b.setFont(new Font("Arial",Font.BOLD,11));
        b.setBorder(new EmptyBorder(6,12,6,12));
        return b;
    }

    JButton buildSmallDangerBtn(String text) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(239,68,68,getModel().isRollover()?255:180));
                g2.fillRoundRect(0,0,getWidth(),getHeight(),8,8);
                super.paintComponent(g); g2.dispose();
            }
        };
        b.setFont(new Font("Arial",Font.BOLD,11)); b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6,10,6,10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    JButton buildGhostBtn(String text) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover()?SURFACE3:SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g2.setColor(BORDER); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,10,10);
                super.paintComponent(g); g2.dispose();
            }
        };
        b.setFont(new Font("Arial",Font.BOLD,12)); b.setForeground(TEXT2);
        b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9,18,9,18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    JButton buildFilterBtn(String text) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = text.equals(selectedFilter);
                g2.setColor(active?ACCENT:SURFACE2);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),20,20);
                if (!active) { g2.setColor(BORDER); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,20,20); }
                super.paintComponent(g); g2.dispose();
            }
        };
        b.setFont(new Font("Arial",Font.BOLD,11));
        b.setForeground(text.equals(selectedFilter)?Color.WHITE:TEXT2);
        b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(5,12,5,12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> vehicleGrid.repaint());
        return b;
    }

    // ── ENTRY POINT ──────────────────────────────────────────────────────────
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) {}
        UIManager.put("OptionPane.background", new Color(13,18,32));
        UIManager.put("Panel.background", new Color(13,18,32));
        UIManager.put("OptionPane.messageForeground", new Color(226,232,240));
        SwingUtilities.invokeLater(VehicleRentalApp::new);
    }
}