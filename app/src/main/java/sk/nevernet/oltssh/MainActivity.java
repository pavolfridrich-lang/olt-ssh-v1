package sk.nevernet.oltssh;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.jcraft.jsch.ChannelShell;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class MainActivity extends Activity {

    private TextView consoleOutput;
    private ScrollView scrollView;
    private Session session;
    private ChannelShell channel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));
        root.setPadding(24, 24, 24, 24);

        EditText ipInput = makeInput("IP adresa OLT (napr. 10.0.0.1)", InputType.TYPE_CLASS_TEXT);
        EditText portInput = makeInput("SSH Port (22)", InputType.TYPE_CLASS_NUMBER);
        portInput.setText("22");
        EditText userInput = makeInput("Meno (napr. root)", InputType.TYPE_CLASS_TEXT);
        EditText passInput = makeInput("Heslo", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        Button connectBtn = new Button(this);
        connectBtn.setText("PRIPOJIŤ SSH");
        connectBtn.setBackgroundColor(Color.parseColor("#1E88E5"));
        connectBtn.setTextColor(Color.WHITE);

        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f);
        scrollParams.topMargin = 20;
        scrollView.setLayoutParams(scrollParams);

        consoleOutput = new TextView(this);
        consoleOutput.setTextColor(Color.parseColor("#00FF66"));
        consoleOutput.setTypeface(Typeface.MONOSPACE);
        consoleOutput.setTextSize(12);
        consoleOutput.setPadding(16, 16, 16, 16);
        consoleOutput.setText("Pripravene na pripojenie...\n");
        scrollView.addView(consoleOutput);

        root.addView(ipInput);
        root.addView(portInput);
        root.addView(userInput);
        root.addView(passInput);
        root.addView(connectBtn);
        root.addView(scrollView);
        setContentView(root);

        connectBtn.setOnClickListener(v -> {
            String host = ipInput.getText().toString().trim();
            int port = Integer.parseInt(portInput.getText().toString().trim().isEmpty() ? "22" : portInput.getText().toString().trim());
            String user = userInput.getText().toString().trim();
            String pass = passInput.getText().toString();

            appendConsole("\n--- Pripajam na " + host + ":" + port + " ---\n");
            new Thread(() -> connectSsh(host, port, user, pass)).start();
        });
    }

    private EditText makeInput(String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(Color.GRAY);
        et.setTextColor(Color.WHITE);
        et.setInputType(inputType);
        return et;
    }

    private void connectSsh(String host, int port, String user, String pass) {
        try {
            disconnect();
            JSch jsch = new JSch();
            session = jsch.getSession(user, host, port);
            session.setPassword(pass);

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);
            session.connect(10000);

            channel = (ChannelShell) session.openChannel("shell");
            InputStream in = channel.getInputStream();
            channel.connect(5000);

            byte[] buffer = new byte[1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                String text = new String(buffer, 0, read, StandardCharsets.UTF_8);
                appendConsole(text);
            }
        } catch (Exception e) {
            appendConsole("\n[CHYBA]: " + e.getMessage() + "\n");
        }
    }

    private void appendConsole(String text) {
        runOnUiThread(() -> {
            consoleOutput.append(text);
            scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    private void disconnect() {
        try {
            if (channel != null) channel.disconnect();
            if (session != null) session.disconnect();
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        disconnect();
        super.onDestroy();
    }
}
