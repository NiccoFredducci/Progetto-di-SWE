package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.domain.*;
import java.awt.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Shared create/edit forms. Associations are selected by identity, not display name. */
final class ContentEditorPanel extends JPanel {
    private record Choice(UUID id, String label) { public String toString(){ return label; } }
    private final CatalogService catalog;
    private final CatalogMedia film;
    private final CatalogAuthor author;
    private final boolean filmMode;
    private final UUID id;
    private final Runnable back;
    private final RoundedTextField name = new RoundedTextField(24);
    private final JTextArea description = new JTextArea(0, 24);
    private final JComboBox<Choice> authors = new JComboBox<>();
    private final JPanel selections = new JPanel();
    private final Map<UUID,JCheckBox> checks = new LinkedHashMap<>();
    private final JLabel fileLabel = new JLabel("Nessun file");
    private final JPanel preview = new JPanel(new BorderLayout());
    private Path file, image;
    private String color;
    private FlatButton removeImage;
    private FlatButton genrePicker;
    private FilmSelectionPanel filmSelection;
    private final JTextArea selectedGenres = new JTextArea(2, 20);
    private String initial;
    private final JTextArea genres = new JTextArea(2, 20);

    ContentEditorPanel(CatalogService catalog, boolean filmMode, CatalogMedia film, CatalogAuthor author, Runnable back) {
        this.catalog=catalog; this.filmMode=filmMode; this.film=film; this.author=author; this.back=back;
        id=film!=null?film.id():author!=null?author.id():UUID.randomUUID();
        color=film!=null&&film.coverColorHex()!=null?film.coverColorHex():author!=null&&author.avatarColorHex()!=null?author.avatarColorHex():UiTheme.fallbackAvatarColor(id.toString());
        file=film==null?null:film.filePath();
        image=filmMode?(film==null?null:film.coverPath()):(author==null?null:author.photoPath());
        name.setText(film!=null?film.title():author!=null?author.name():"");
        description.setText(Objects.toString(film!=null?film.description():author!=null?author.description():null,""));
        setLayout(new BorderLayout(0,UiMetrics.PAGE_PADDING)); setBackground(UiTheme.SPACE_INDIGO);
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,UiMetrics.PAGE_PADDING,UiMetrics.PAGE_MARGIN,UiMetrics.PAGE_PADDING));
        JPanel header=new JPanel(new BorderLayout()); header.setOpaque(false);
        FlatButton cancel=new FlatButton("Indietro"); cancel.setIcon(UiIcon.back()); cancel.addActionListener(e->cancel());
        header.add(cancel,BorderLayout.WEST);
        JLabel heading=label((film!=null||author!=null?"Modifica ":"Aggiungi ")+(filmMode?"film":"autore"));
        heading.setHorizontalAlignment(SwingConstants.CENTER); heading.setFont(UiTheme.font(24,Font.PLAIN));
        header.add(heading,BorderLayout.CENTER); header.add(Box.createRigidArea(new Dimension(cancel.getPreferredSize().width,0)),BorderLayout.EAST); add(header,BorderLayout.NORTH);
        JPanel fields=new JPanel(); fields.setOpaque(false); fields.setLayout(new BoxLayout(fields,BoxLayout.Y_AXIS));
        name.setBackground(UiTheme.HONEYDEW); name.setForeground(UiTheme.SPACE_INDIGO); name.setFont(UiTheme.font(17,Font.PLAIN));
        fields.add(label(filmMode?"Titolo (obbligatorio)":"Nome (obbligatorio)")); fields.add(name);
        if(filmMode){
            fields.add(label("File video (obbligatorio)"));
            FlatButton choose=new FlatButton("Scegli video"); choose.reserveLabelSpace("Scegli video"); choose.addActionListener(e->{Path p=choose(false); if(p!=null){file=p; refresh();}});
            fields.add(choose); fileLabel.setForeground(UiTheme.HONEYDEW); fields.add(fileLabel);
        }
        fields.add(label("Descrizione")); description.setLineWrap(true); description.setWrapStyleWord(true); description.setFont(UiTheme.font(16,Font.PLAIN)); description.setBackground(UiTheme.HONEYDEW);description.setForeground(UiTheme.SPACE_INDIGO);description.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        fields.add(roundedDescription());
        if(filmMode){
            fields.add(label("Autore")); JPanel authorRow=new JPanel(new BorderLayout(UiMetrics.BUTTON_MARGIN, 0)); authorRow.setOpaque(false);
            fillAuthors(film==null?null:film.authorId().orElse(null)); authorRow.add(authorPicker(),BorderLayout.CENTER);
            FlatButton addAuthor=plusButton(); addAuthor.addActionListener(e->quickAuthor()); authorRow.add(addAuthor,BorderLayout.EAST); fields.add(authorRow);
        }
        fields.add(label(filmMode?"Generi":"Film prodotti"));
        selections.setOpaque(true);selections.setBackground(UiTheme.DUSK_BLUE); selections.setLayout(new BoxLayout(selections,BoxLayout.Y_AXIS));
        fillChecks(filmMode?(film==null?Set.of():film.sectionIds()):author==null?Set.of():catalog.mediaByAuthor(id).stream().map(CatalogMedia::id).collect(java.util.stream.Collectors.toSet()));
        if (filmMode) {
            JPanel genreRow = new JPanel(new BorderLayout(UiMetrics.BUTTON_MARGIN, 0));
            genreRow.setOpaque(false);
            genrePicker = new FlatButton("Scegli generi");
            genrePicker.addActionListener(e -> showGenreMenu());
            genreRow.add(genrePicker, BorderLayout.CENTER);
            FlatButton plus = plusButton();
            plus.setToolTipText("Crea genere");
            plus.addActionListener(e -> quickSection());
            genreRow.add(plus, BorderLayout.EAST);
            fields.add(genreRow);
            styleSummary(selectedGenres); fields.add(selectedGenres);
        } else {
            filmSelection = new FilmSelectionPanel(catalog.media(), selected(), this::refresh); fields.add(filmSelection);
            styleSummary(genres);
            fields.add(genres);
        }
        alignFields(fields);
        JPanel right=new JPanel(); right.setOpaque(false); right.setLayout(new BoxLayout(right,BoxLayout.Y_AXIS)); preview.setOpaque(false); preview.setAlignmentX(CENTER_ALIGNMENT); right.add(preview);
        FlatButton load=new FlatButton(filmMode?"Carica locandina":"Carica foto"); load.addActionListener(e->{
            if(filmMode) JOptionPane.showMessageDialog(this,"La locandina verrà ritagliata al rapporto verticale 3:4.");
            Path p=choose(true); if(p!=null){image=p; refresh();}
        }); FlatButton remove=new FlatButton("Rimuovi"); remove.reserveLabelSpace("Cambia colore", "Rimuovi"); removeImage=remove; remove.addActionListener(e->{
            if(image==null){Color chosen=JColorChooser.showDialog(this,"Colore segnaposto",UiTheme.colorFromHex(color,UiTheme.DUSK_BLUE));if(chosen!=null)color=String.format("#%06X",chosen.getRGB()&0xffffff);}
            else image=null;refresh();});
        JPanel imageActions=new JPanel(); imageActions.setOpaque(false); imageActions.add(load); imageActions.add(remove); right.add(imageActions);
        JPanel sheet=new JPanel(new GridBagLayout()); sheet.setOpaque(false);
        GridBagConstraints c=new GridBagConstraints(); c.gridx=0;c.gridy=0;c.weightx=.7;c.anchor=GridBagConstraints.NORTHWEST;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(0,0,0,18); fields.setPreferredSize(new Dimension(570, fields.getPreferredSize().height)); sheet.add(fields,c);
        c.gridx=1;c.weightx=.3;c.insets=new Insets(0,0,0,0);sheet.add(right,c);
        JPanel center=new JPanel(new GridBagLayout());center.setOpaque(false);GridBagConstraints top=new GridBagConstraints();top.weighty=1;top.anchor=GridBagConstraints.NORTH;center.add(sheet,top);
        add(FadeViewport.scrollPane(center, false, UiTheme.SPACE_INDIGO, UiMetrics.CATALOG_VERTICAL_FADE), BorderLayout.CENTER);
        FlatButton save=new FlatButton("Salva");save.addActionListener(e->save()); JPanel footer=new JPanel(new FlowLayout(FlowLayout.RIGHT));footer.setOpaque(false);footer.add(save);add(footer,BorderLayout.SOUTH);
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){refresh();}public void removeUpdate(javax.swing.event.DocumentEvent e){refresh();}public void changedUpdate(javax.swing.event.DocumentEvent e){refresh();}});
        refresh();initial=snapshot();CatalogDestinationPanel.installEscapeBack(this,this::cancel);UiKeyboardNavigation.install(this);
        name.addActionListener(e->save());
    }

    private FlatButton plusButton() {
        FlatButton button = FlatButton.circle(null);
        button.setText("+");
        return button;
    }
    private FlatButton authorPicker() {
        authorButton = new FlatButton(Objects.toString(authors.getSelectedItem()));
        authorButton.addActionListener(e -> {
            FormPopupMenu menu = new FormPopupMenu(authorButton);
            if (authors.getItemCount() == 1) menu.addChoice("Nessun autore nel catalogo. Usa + per aggiungerne uno.", null);
            for (int i = 0; i < authors.getItemCount(); i++) {
                Choice choice = authors.getItemAt(i);
                menu.addChoice(choice.label(), () -> {
                    authors.setSelectedItem(choice);
                    authorButton.setText(choice.label());
                });
            }
            menu.open();
        });
        return authorButton;
    }
    private JScrollPane roundedDescription() {
        description.setOpaque(false);
        JScrollPane scroll = new JScrollPane() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(UiTheme.HONEYDEW);
                int arc = UiMetrics.FORM_FIELD_CORNER_RADIUS * 2;
                g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, arc, arc);
                g.dispose();
                super.paintComponent(graphics);
            }

            @Override protected void paintBorder(Graphics graphics) {
                boolean highlighted = UiKeyboardNavigation.isHighlighted(description);
                new UiRoundedBorder(highlighted ? UiTheme.FIELD_FOCUS : UiTheme.FIELD_OUTLINE,
                        highlighted ? 3 : 1, UiMetrics.FORM_FIELD_CORNER_RADIUS, 2, 5)
                        .paintBorder(this, graphics, 0, 0, getWidth(), getHeight());
            }
        };
        FadeViewport.installOn(scroll, description, false, UiTheme.HONEYDEW, 8);
        scroll.putClientProperty(javax.swing.text.JTextComponent.class, description);
        scroll.setBorder(new UiRoundedBorder(UiTheme.FIELD_OUTLINE, 1, UiMetrics.FORM_FIELD_CORNER_RADIUS, 2, 5));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(100, UiMetrics.DESCRIPTION_FIELD_HEIGHT));
        return scroll;
    }
    private void styleSummary(JTextArea area) {
        area.setEditable(false); area.setFocusable(false); area.setOpaque(false);
        area.setForeground(UiTheme.HONEYDEW); area.setFont(UiTheme.font(14,Font.PLAIN));
        area.setLineWrap(true); area.setWrapStyleWord(true);
    }
    private void alignFields(JPanel fields) {
        Component[] components = fields.getComponents();
        fields.removeAll();
        for (Component component : components) {
            if (component instanceof JComponent jc) {
                jc.setAlignmentX(LEFT_ALIGNMENT);
                Dimension preferred = jc.getPreferredSize();
                int height = Math.max(preferred.height, component instanceof JPanel ? UiMetrics.ICON_BUTTON_SIZE : 0);
                jc.setMaximumSize(new Dimension(component instanceof FlatButton ? preferred.width : Integer.MAX_VALUE, height));
                if (component instanceof JLabel) fields.add(Box.createVerticalStrut(10));
                fields.add(jc);
                fields.add(Box.createVerticalStrut(5));
            }
        }
    }
    private JLabel label(String s){JLabel l=new JLabel(s);l.setForeground(UiTheme.HONEYDEW);l.setFont(UiTheme.font(15,Font.PLAIN));l.setAlignmentX(LEFT_ALIGNMENT);return l;}
    private Set<UUID> selected(){if(filmSelection!=null)return filmSelection.selected();Set<UUID> ids=new HashSet<>();checks.forEach((key,value)->{if(value.isSelected())ids.add(key);});return ids;}
    private UUID selectedAuthor(){Choice c=(Choice)authors.getSelectedItem();return c==null?null:c.id();}
    private void fillAuthors(UUID selected){authors.removeAllItems();authors.addItem(new Choice(null,"Nessuno"));for(var a:catalog.authors()){Choice c=new Choice(a.id(),a.name());authors.addItem(c);if(a.id().equals(selected))authors.setSelectedItem(c);}if(authorButton!=null)authorButton.setText(Objects.toString(authors.getSelectedItem()));}
    private void fillChecks(Set<UUID> chosen){selections.removeAll();checks.clear();if(filmMode){for(var s:catalog.sections().stream().sorted(Comparator.comparing(CatalogSection::name,java.text.Collator.getInstance(Locale.ITALIAN))).toList())addCheck(s.id(),s.name(),chosen);}else{for(var m:catalog.media().stream().sorted(Comparator.comparing(CatalogMedia::title,java.text.Collator.getInstance(Locale.ITALIAN))).toList())addCheck(m.id(),m.title(),chosen);}selections.revalidate();selections.repaint();}
    private void addCheck(UUID key,String title,Set<UUID> chosen){JCheckBox box=new JCheckBox(title,chosen.contains(key));box.setFont(UiTheme.font(14,Font.PLAIN));box.setForeground(UiTheme.HONEYDEW);box.setOpaque(false);checks.put(key,box);selections.add(box);box.addActionListener(e->refresh());}
    private void showGenreMenu() {
        FormPopupMenu menu = new FormPopupMenu(genrePicker);
        for (JCheckBox source : checks.values()) {
            menu.addChoice(source.getText(), source.isSelected(), () -> {
                source.setSelected(!source.isSelected());
                refresh();
            });
        }
        if (checks.isEmpty()) {
            menu.addChoice("Nessun genere disponibile", null);
        }
        menu.open();
    }

    private FlatButton authorButton;
    private void quickAuthor(){String n=JOptionPane.showInputDialog(this,"Nome autore (salvato subito nel catalogo)");if(n==null)return;try{fillAuthors(catalog.addAuthor(CatalogAuthor.create(n)).id());}catch(RuntimeException e){error(e);}}
    private void quickSection(){String n=JOptionPane.showInputDialog(this,"Nome genere (salvato subito nel catalogo)");if(n==null)return;try{Set<UUID> ids=selected();ids.add(catalog.createSection(n).id());fillChecks(ids);refresh();UiKeyboardNavigation.refreshControls(this);}catch(RuntimeException e){error(e);}}
    private Path choose(boolean photo){Path folder=Path.of("data",photo?"locandine":"video");try{Files.createDirectories(folder);}catch(java.io.IOException ignored){}JFileChooser chooser=new JFileChooser(folder.toFile());chooser.setFileFilter(photo?new FileNameExtensionFilter("Immagini","png","jpg","jpeg","gif","bmp"):new FileNameExtensionFilter("Video","mp4","mkv","avi","mov","webm","m4v","mpeg","mpg","wmv"));return chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION?chooser.getSelectedFile().toPath():null;}
    private void refresh(){if(genrePicker!=null){
            String summary = String.join(", ", checks.values().stream().filter(JCheckBox::isSelected).map(JCheckBox::getText).toList());
            selectedGenres.setText(summary.isEmpty() ? "Nessun genere selezionato." : summary);
            genrePicker.setToolTipText(selectedGenres.getText());
        }if(removeImage!=null) removeImage.setText(image==null?"Cambia colore":"Rimuovi");fileLabel.setText(file==null?"Nessun file":file.getFileName().toString());String n=name.getText().isBlank()?"Anteprima":name.getText();
        preview.removeAll(); if(filmMode){
            PosterIcon icon = new PosterIcon(new CatalogMedia(id,Path.of("preview"),n,null,image,null,Set.of(),color),180);
            JLabel poster = new JLabel(icon) {
                @Override protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics);
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(UiTheme.HONEYDEW);
                    UiGraphics.drawRoundedOutline(g, (getWidth() - icon.getIconWidth()) / 2,
                            (getHeight() - icon.getIconHeight()) / 2, icon.getIconWidth(), icon.getIconHeight(),
                            UiMetrics.CATALOG_CARD_CORNER_RADIUS, 1);
                    g.dispose();
                }
            };
            preview.add(poster,BorderLayout.CENTER);preview.setPreferredSize(new Dimension(180,240));}
        else {preview.add(new AvatarView(n.substring(0,1).toUpperCase(Locale.ROOT),UiTheme.colorFromHex(color,UiTheme.DUSK_BLUE),image,150));preview.setPreferredSize(new Dimension(150,150));
            Set<UUID> ids = selected();
            var works = catalog.media().stream().filter(m -> ids.contains(m.id())).toList();
            var counts = FilmCatalogController.genreCounts(works, catalog.sections());
            genres.setText(counts.isEmpty() ? "Generi: nessun genere associato." : "Generi: " + String.join(", ", counts.stream()
                    .map(g -> g.genre().name() + " (" + g.filmCount() + ")").toList()));}
        preview.revalidate();preview.repaint();}
    private String snapshot(){return name.getText()+"\u0000"+description.getText()+"\u0000"+file+"\u0000"+image+"\u0000"+selectedAuthor()+"\u0000"+new TreeSet<>(selected())+color;}
    private void cancel(){if(snapshot().equals(initial)||JOptionPane.showConfirmDialog(this,"Scartare le modifiche non salvate?","Conferma",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)back.run();}
    private void save(){try{if(name.getText().isBlank())throw new IllegalArgumentException("Il nome o titolo è obbligatorio.");if(filmMode){if(file==null)throw new IllegalArgumentException("Il file video è obbligatorio.");if(!file.equals(film==null?null:film.filePath())&&(!Files.isRegularFile(file)||!file.toString().toLowerCase(Locale.ROOT).matches(".*\\.(mp4|mkv|avi|mov|webm|m4v|mpeg|mpg|wmv)$")))throw new IllegalArgumentException("Selezionare un file video valido.");catalog.addMedia(new CatalogMedia(id,file,name.getText(),description.getText(),image,selectedAuthor(),selected(),color));}
        else{Set<UUID> ids=selected();if(catalog.media().stream().anyMatch(m->ids.contains(m.id())&&m.authorId().isPresent()&&!m.authorId().get().equals(id))&&JOptionPane.showConfirmDialog(this,"Alcuni film hanno già un autore. Sostituire l'associazione?","Conferma",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;catalog.saveAuthorWithMedia(new CatalogAuthor(id,name.getText(),image,description.getText(),color),ids);}back.run();}catch(RuntimeException e){error(e);}}
    private void error(RuntimeException e){JOptionPane.showMessageDialog(this,e.getMessage(),"Impossibile salvare",JOptionPane.ERROR_MESSAGE);}
}
