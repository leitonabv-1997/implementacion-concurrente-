package vista;

import java.awt.EventQueue;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Locale;
import java.util.ResourceBundle;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import controlador.logica_ventana;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.JProgressBar;
import javax.swing.JPopupMenu;
import javax.swing.JMenuItem;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;

/**
 * Vista Optimizada: Ventana de Gestión de Contactos
 * Soporta Internacionalización (i18n) y Diseño Visual Mejorado.
 */
public class ventana extends JFrame {

	// ==================== COMPONENTES UI ====================
	public JPanel contentPane;
	public JTextField txt_nombres, txt_telefono, txt_email, txt_buscar;
	public JCheckBox chb_favorito;
	public JComboBox<String> cmb_categoria, cmb_idioma;
	public JButton btn_add, btn_modificar, btn_eliminar, btn_exportar, btn_limpiar;
	public JTable tbl_contactos;
	public DefaultTableModel modeloTabla;
	public JScrollPane scrTabla;
	public JTabbedPane tabbedPane;
	public JProgressBar progressBar;
	public JPopupMenu popupMenu;
	public JMenuItem menuModificar, menuEliminar, menuFavorito;
	public JLabel lbl_notificacion; // Etiqueta para notificaciones en segundo plano

	// ETIQUETAS Y TÍTULOS (para actualizar con i18n)
	public JLabel lbl_tituloPrincipal, lbl_nom, lbl_tel, lbl_ema, lbl_cat, lbl_bus;
	public JLabel lbl_totalContactos, lbl_familia, lbl_amigos, lbl_trabajo, lbl_favoritos, lbl_porcentajeFavoritos;
	public JLabel lbl_statTotal, lbl_statFavs, lbl_statFam, lbl_statAmig, lbl_statTrab, lbl_statPorc, lbl_statsTitle;

	// ==================== I18N ====================
	public ResourceBundle bundle;

	// ==================== COLORES PREMIUM ====================
	private static final Color COLOR_PRIMARIO = new Color(63, 81, 181); // Indigo
	private static final Color COLOR_FONDO = new Color(245, 245, 245);
	private static final Color COLOR_BLANCO = Color.WHITE;
	private static final Color COLOR_TEXTO = new Color(33, 33, 33);
	private static final Color COLOR_ACCENTO = new Color(0, 150, 136); // Teal
	private static final Color COLOR_ROJO = new Color(244, 67, 54);
	private static final Color COLOR_NARANJA = new Color(255, 152, 0);

	/**
	 * Lanzar aplicación
	 */
	public static void main(String[] args) {
		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch (Exception e) {
		}

		EventQueue.invokeLater(() -> {
			try {
				ventana frame = new ventana();
				frame.setVisible(true);
			} catch (Exception e) {
				e.printStackTrace();
			}
		});
	}

	public ventana() {
		cambiarIdioma("es");

		configurarVentana();
		crearComponentes();
		crearMenuContextual();

		// El controlador manejará la lógica
		new logica_ventana(this);
	}

	private void configurarVentana() {
		setTitle(bundle.getString("window.title"));
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setMinimumSize(new Dimension(1100, 780));
		setLocationRelativeTo(null);

		contentPane = new JPanel();
		contentPane.setBackground(COLOR_FONDO);
		contentPane.setBorder(new EmptyBorder(15, 15, 15, 15));
		contentPane.setLayout(new BorderLayout(0, 15));
		setContentPane(contentPane);
	}

	public void cambiarIdioma(String lang) {
		Locale locale = new Locale(lang);
		bundle = ResourceBundle.getBundle("recursos.messages", locale);
		if (this.isVisible()) {
			actualizarTextos();
		}
	}

	public void actualizarTextos() {
		setTitle(bundle.getString("window.title"));
		lbl_tituloPrincipal.setText(bundle.getString("label.title"));
		lbl_nom.setText(bundle.getString("label.name"));
		lbl_tel.setText(bundle.getString("label.phone"));
		lbl_ema.setText(bundle.getString("label.email"));
		lbl_cat.setText(bundle.getString("label.category"));
		chb_favorito.setText(bundle.getString("label.favorite"));
		lbl_bus.setText(bundle.getString("label.search"));

		btn_add.setText(bundle.getString("button.add"));
		btn_modificar.setText(bundle.getString("button.edit"));
		btn_eliminar.setText(bundle.getString("button.delete"));
		btn_exportar.setText(bundle.getString("button.export"));
		btn_limpiar.setText(bundle.getString("button.clear"));

		tabbedPane.setTitleAt(0, bundle.getString("tab.contacts"));
		tabbedPane.setTitleAt(1, bundle.getString("tab.stats"));

		// Estadísticas
		lbl_statsTitle.setText(bundle.getString("stats.title"));
		lbl_statTotal.setText(bundle.getString("stats.total"));
		lbl_statFavs.setText(bundle.getString("stats.favorites"));
		lbl_statFam.setText(bundle.getString("stats.family"));
		lbl_statAmig.setText(bundle.getString("stats.friends"));
		lbl_statTrab.setText(bundle.getString("stats.work"));
		lbl_statPorc.setText(bundle.getString("stats.percent_favorites"));

		// Combo Categoria
		String sel = (String) cmb_categoria.getSelectedItem();
		int idx = cmb_categoria.getSelectedIndex();
		cmb_categoria.removeAllItems();
		cmb_categoria.addItem(bundle.getString("cat.default"));
		cmb_categoria.addItem(bundle.getString("cat.family"));
		cmb_categoria.addItem(bundle.getString("cat.friends"));
		cmb_categoria.addItem(bundle.getString("cat.work"));
		if (idx >= 0)
			cmb_categoria.setSelectedIndex(idx);

		// Menu contextual
		menuModificar.setText(bundle.getString("menu.edit"));
		menuEliminar.setText(bundle.getString("menu.delete"));
		menuFavorito.setText(bundle.getString("menu.fav_toggle"));

		// Tabla
		String[] columnas = {
				bundle.getString("label.name").replace(":", ""),
				bundle.getString("label.phone").replace(":", ""),
				bundle.getString("label.email").replace(":", ""),
				bundle.getString("label.category").replace(":", ""),
				bundle.getString("label.favorite")
		};
		modeloTabla.setColumnIdentifiers(columnas);

		progressBar.setString(bundle.getString("label.ready"));
	}

	private void crearComponentes() {
		// ------ CABECERA CON TITULO Y SELECTOR DE IDIOMA ------
		JPanel panelHeader = new JPanel(new BorderLayout());
		panelHeader.setBackground(COLOR_FONDO);

		lbl_tituloPrincipal = new JLabel(bundle.getString("label.title"), JLabel.LEFT);
		lbl_tituloPrincipal.setFont(new Font("Segoe UI", Font.BOLD, 28));
		lbl_tituloPrincipal.setForeground(COLOR_PRIMARIO);
		panelHeader.add(lbl_tituloPrincipal, BorderLayout.WEST);

		JPanel panelLang = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		panelLang.setBackground(COLOR_FONDO);
		JLabel lblLang = new JLabel("Idioma / Language:");
		lblLang.setFont(new Font("Segoe UI", Font.PLAIN, 12));
		cmb_idioma = new JComboBox<>(new String[] { "Español", "English", "Français" });
		cmb_idioma.setFont(new Font("Segoe UI", Font.BOLD, 12));
		panelLang.add(lblLang);
		panelLang.add(cmb_idioma);
		panelHeader.add(panelLang, BorderLayout.EAST);

		contentPane.add(panelHeader, BorderLayout.NORTH);

		// ------ TABS ------
		tabbedPane = new JTabbedPane();
		tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 15));

		tabbedPane.addTab(bundle.getString("tab.contacts"), crearPanelContactos());
		tabbedPane.addTab(bundle.getString("tab.stats"), crearPanelEstadisticas());

		contentPane.add(tabbedPane, BorderLayout.CENTER);

		// ------ BARRA DE ESTADO (Notificaciones y Progreso) ------
		JPanel panelSur = new JPanel(new BorderLayout(10, 0));
		panelSur.setBackground(COLOR_FONDO);

		lbl_notificacion = new JLabel("");
		lbl_notificacion.setFont(new Font("Segoe UI", Font.BOLD, 13));
		lbl_notificacion.setForeground(COLOR_ACCENTO);
		lbl_notificacion.setBorder(new EmptyBorder(0, 5, 0, 5));

		progressBar = new JProgressBar(0, 100);
		progressBar.setStringPainted(true);
		progressBar.setString(bundle.getString("label.ready"));
		progressBar.setFont(new Font("Segoe UI", Font.PLAIN, 12));
		progressBar.setPreferredSize(new Dimension(0, 25));

		panelSur.add(lbl_notificacion, BorderLayout.WEST);
		panelSur.add(progressBar, BorderLayout.CENTER);
		
		contentPane.add(panelSur, BorderLayout.SOUTH);
	}

	private JPanel crearPanelContactos() {
		JPanel panel = new JPanel(new BorderLayout(0, 15));
		panel.setBackground(COLOR_FONDO);
		panel.setBorder(new EmptyBorder(15, 10, 10, 10));

		// FORMULARIO Y BOTONES
		JPanel panelTop = new JPanel(new BorderLayout(20, 0));
		panelTop.setBackground(COLOR_BLANCO);
		panelTop.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 5, 0, 0, COLOR_PRIMARIO),
				new EmptyBorder(20, 20, 20, 20)));

		// Subpanel Formulario
		JPanel panelForm = new JPanel(new GridBagLayout());
		panelForm.setBackground(COLOR_BLANCO);
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(8, 5, 8, 5);
		gbc.fill = GridBagConstraints.HORIZONTAL;

		// Nombre
		gbc.gridx = 0;
		gbc.gridy = 0;
		panelForm.add(lbl_nom = crearEtiqueta(bundle.getString("label.name")), gbc);
		gbc.gridx = 1;
		gbc.weightx = 1.0;
		panelForm.add(txt_nombres = crearCampoTexto(), gbc);

		// Telefono
		gbc.gridx = 0;
		gbc.gridy = 1;
		gbc.weightx = 0;
		panelForm.add(lbl_tel = crearEtiqueta(bundle.getString("label.phone")), gbc);
		gbc.gridx = 1;
		gbc.weightx = 1.0;
		panelForm.add(txt_telefono = crearCampoTexto(), gbc);

		// Email
		gbc.gridx = 0;
		gbc.gridy = 2;
		gbc.weightx = 0;
		panelForm.add(lbl_ema = crearEtiqueta(bundle.getString("label.email")), gbc);
		gbc.gridx = 1;
		gbc.weightx = 1.0;
		panelForm.add(txt_email = crearCampoTexto(), gbc);

		// Categoria y Favorito
		gbc.gridx = 0;
		gbc.gridy = 3;
		gbc.weightx = 0;
		panelForm.add(lbl_cat = crearEtiqueta(bundle.getString("label.category")), gbc);
		gbc.gridx = 1;
		JPanel pCatFav = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
		pCatFav.setBackground(COLOR_BLANCO);
		cmb_categoria = new JComboBox<>(new String[] {
				bundle.getString("cat.default"), bundle.getString("cat.family"),
				bundle.getString("cat.friends"), bundle.getString("cat.work")
		});
		cmb_categoria.setPreferredSize(new Dimension(200, 35));
		chb_favorito = new JCheckBox(bundle.getString("label.favorite"));
		chb_favorito.setBackground(COLOR_BLANCO);
		chb_favorito.setFont(new Font("Segoe UI", Font.BOLD, 13));
		chb_favorito.setForeground(COLOR_NARANJA);
		pCatFav.add(cmb_categoria);
		pCatFav.add(chb_favorito);
		panelForm.add(pCatFav, gbc);

		panelTop.add(panelForm, BorderLayout.CENTER);

		// Subpanel Botones
		JPanel panelBtns = new JPanel(new GridLayout(5, 1, 0, 10));
		panelBtns.setBackground(COLOR_BLANCO);
		panelBtns.setPreferredSize(new Dimension(180, 0));
		btn_add = crearBoton(bundle.getString("button.add"), COLOR_ACCENTO);
		btn_modificar = crearBoton(bundle.getString("button.edit"), COLOR_NARANJA);
		btn_eliminar = crearBoton(bundle.getString("button.delete"), COLOR_ROJO);
		btn_exportar = crearBoton(bundle.getString("button.export"), new Color(103, 58, 183));
		btn_limpiar = crearBoton(bundle.getString("button.clear"), new Color(158, 158, 158));
		panelBtns.add(btn_add);
		panelBtns.add(btn_modificar);
		panelBtns.add(btn_eliminar);
		panelBtns.add(btn_exportar);
		panelBtns.add(btn_limpiar);

		panelTop.add(panelBtns, BorderLayout.EAST);
		panel.add(panelTop, BorderLayout.NORTH);

		// BUSQUEDA Y TABLA
		JPanel panelCenter = new JPanel(new BorderLayout(0, 10));
		panelCenter.setBackground(COLOR_FONDO);

		JPanel pSearch = new JPanel(new BorderLayout(15, 0));
		pSearch.setBackground(COLOR_BLANCO);
		pSearch.setBorder(new EmptyBorder(12, 15, 12, 15));
		lbl_bus = crearEtiqueta(bundle.getString("label.search"));
		lbl_bus.setForeground(COLOR_PRIMARIO);
		txt_buscar = crearCampoTexto();
		pSearch.add(lbl_bus, BorderLayout.WEST);
		pSearch.add(txt_buscar, BorderLayout.CENTER);
		panelCenter.add(pSearch, BorderLayout.NORTH);

		// Tabla
		String[] columnas = { "Nombre", "Teléfono", "Email", "Categoría", "Favorito" };
		modeloTabla = new DefaultTableModel(columnas, 0) {
			@Override
			public boolean isCellEditable(int r, int c) {
				return false;
			}

			@Override
			public Class<?> getColumnClass(int c) {
				return (c == 4) ? Boolean.class : String.class;
			}
		};
		tbl_contactos = new JTable(modeloTabla);
		tbl_contactos.setRowHeight(35);
		tbl_contactos.setFont(new Font("Segoe UI", Font.PLAIN, 14));
		tbl_contactos.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
		tbl_contactos.setSelectionBackground(new Color(232, 234, 246));
		tbl_contactos.setSelectionForeground(Color.BLACK);
		tbl_contactos.setShowVerticalLines(false);
		tbl_contactos.setGridColor(new Color(224, 224, 224));

		scrTabla = new JScrollPane(tbl_contactos);
		scrTabla.setBorder(BorderFactory.createLineBorder(new Color(224, 224, 224)));
		panelCenter.add(scrTabla, BorderLayout.CENTER);

		panel.add(panelCenter, BorderLayout.CENTER);

		return panel;
	}

	private JPanel crearPanelEstadisticas() {
		JPanel panel = new JPanel(new GridBagLayout());
		panel.setBackground(COLOR_FONDO);

		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(15, 15, 15, 15);
		gbc.fill = GridBagConstraints.BOTH;
		gbc.weightx = 1.0;

		lbl_statsTitle = new JLabel(bundle.getString("stats.title"), JLabel.CENTER);
		lbl_statsTitle.setFont(new Font("Segoe UI", Font.BOLD, 26));
		lbl_statsTitle.setForeground(COLOR_PRIMARIO);
		gbc.gridwidth = 3;
		gbc.gridx = 0;
		gbc.gridy = 0;
		panel.add(lbl_statsTitle, gbc);

		gbc.gridwidth = 1;
		gbc.weighty = 0.5;

		gbc.gridy = 1;
		gbc.gridx = 0;
		panel.add(crearTarjetaStat(lbl_statTotal = new JLabel(bundle.getString("stats.total")),
				lbl_totalContactos = crearLabelValor("0"), COLOR_PRIMARIO), gbc);
		gbc.gridx = 1;
		panel.add(crearTarjetaStat(lbl_statFavs = new JLabel(bundle.getString("stats.favorites")),
				lbl_favoritos = crearLabelValor("0"), COLOR_NARANJA), gbc);
		gbc.gridx = 2;
		panel.add(crearTarjetaStat(lbl_statPorc = new JLabel(bundle.getString("stats.percent_favorites")),
				lbl_porcentajeFavoritos = crearLabelValor("0%"), Color.MAGENTA), gbc);

		gbc.gridy = 2;
		gbc.gridx = 0;
		panel.add(crearTarjetaStat(lbl_statFam = new JLabel(bundle.getString("stats.family")),
				lbl_familia = crearLabelValor("0"), COLOR_ACCENTO), gbc);
		gbc.gridx = 1;
		panel.add(crearTarjetaStat(lbl_statAmig = new JLabel(bundle.getString("stats.friends")),
				lbl_amigos = crearLabelValor("0"), new Color(30, 136, 229)), gbc);
		gbc.gridx = 2;
		panel.add(crearTarjetaStat(lbl_statTrab = new JLabel(bundle.getString("stats.work")),
				lbl_trabajo = crearLabelValor("0"), COLOR_ROJO), gbc);

		return panel;
	}

	private void crearMenuContextual() {
		popupMenu = new JPopupMenu();
		menuModificar = new JMenuItem(bundle.getString("menu.edit"));
		menuEliminar = new JMenuItem(bundle.getString("menu.delete"));
		menuFavorito = new JMenuItem(bundle.getString("menu.fav_toggle"));
		popupMenu.add(menuModificar);
		popupMenu.add(menuEliminar);
		popupMenu.addSeparator();
		popupMenu.add(menuFavorito);
	}

	// AUXILIARES
	private JLabel crearEtiqueta(String t) {
		JLabel l = new JLabel(t);
		l.setFont(new Font("Segoe UI", Font.BOLD, 14));
		l.setForeground(COLOR_TEXTO);
		return l;
	}

	private JTextField crearCampoTexto() {
		JTextField f = new JTextField();
		f.setPreferredSize(new Dimension(0, 35));
		f.setFont(new Font("Segoe UI", Font.PLAIN, 15));
		f.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(224, 224, 224)),
				new EmptyBorder(5, 10, 5, 10)));
		return f;
	}

	private JButton crearBoton(String t, Color c) {
		JButton b = new JButton(t);
		b.setFont(new Font("Segoe UI", Font.BOLD, 13));
		b.setBackground(c);
		b.setForeground(Color.GRAY);
		b.setFocusPainted(false);
		b.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
		return b;
	}

	private JLabel crearLabelValor(String v) {
		JLabel l = new JLabel(v, JLabel.CENTER);
		l.setFont(new Font("Segoe UI", Font.BOLD, 40));
		return l;
	}

	private JPanel crearTarjetaStat(JLabel title, JLabel value, Color c) {
		JPanel p = new JPanel(new BorderLayout(0, 10));
		p.setBackground(COLOR_BLANCO);
		p.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(224, 224, 224)),
				new EmptyBorder(25, 20, 25, 20)));
		title.setFont(new Font("Segoe UI", Font.BOLD, 14));
		title.setForeground(c);
		title.setHorizontalAlignment(JLabel.CENTER);
		p.add(title, BorderLayout.NORTH);
		p.add(value, BorderLayout.CENTER);
		return p;
	}
}
