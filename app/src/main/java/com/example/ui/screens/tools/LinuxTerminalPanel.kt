package com.example.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.TextSecondaryDark

private data class LinuxTerminalLine(
    val prompt: String,
    val output: String,
    val isError: Boolean = false
)

private data class AndroNixDistro(
    val name: String,
    val tag: String,
    val size: String,
    val description: String,
    val isInstalled: Boolean
)

@Composable
fun LinuxTerminalPanel(
    onShowMessage: (String) -> Unit = {}
) {
    var activeModule by remember { mutableStateOf("desktop") } // "desktop", "installer", "terminal", "vnc"
    var showAppMenuDropdown by remember { mutableStateOf(false) }
    var commandInput by remember { mutableStateOf("") }
    var terminalFullscreen by remember { mutableStateOf(false) }
    var showTerminalWindow by remember { mutableStateOf(true) }

    val distros = remember {
        mutableStateListOf(
            AndroNixDistro("Kali Linux NetHunter", "kali", "450 MB", "Pentesting & Security Auditing Suite", true),
            AndroNixDistro("Ubuntu 24.04 LTS", "ubuntu", "380 MB", "Standard Desktop & Developer Environment", false),
            AndroNixDistro("Debian 12 Bookworm", "debian", "290 MB", "Rock-solid stable Linux distribution", false),
            AndroNixDistro("Arch Linux", "arch", "410 MB", "Rolling release for advanced users", false),
            AndroNixDistro("Alpine Linux", "alpine", "85 MB", "Ultra-lightweight containerized OS", false)
        )
    }

    val history = remember {
        mutableStateListOf(
            LinuxTerminalLine("┌──(kali㉿flashmind)-[~]", "└─# proot-distro login kali", false),
            LinuxTerminalLine("", "[AndroNix] Initializing PRoot container for Kali Linux...\n[OK] Bind mounts established. Rootfs active at /data/data/com.ayush.flashmind.sovereign/files/usr/var/lib/proot-distro/installed-rootfs/kali", false),
            LinuxTerminalLine("┌──(kali㉿flashmind)-[~]", "└─# echo 'AndroNix Complete Engine Initialized Successfully!'", false)
        )
    }

    fun executeCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        if (cmd.isBlank()) return
        val out = when {
            cmd == "clear" -> {
                history.clear()
                ""
            }
            cmd == "ls" || cmd == "ls -la" -> "bin  boot  dev  etc  home  lib  media  mnt  opt  proc  root  run  sbin  srv  sys  tmp  usr  var\nDesktop  Documents  Downloads  Music  Pictures  androix_setup.sh"
            cmd == "pwd" -> "/home/kali"
            cmd == "whoami" -> "kali (AndroNix PRoot Sovereign)"
            cmd == "uname -a" -> "Linux andronix-kali 6.12.0-2056-arm64 GNU/Linux"
            cmd == "msfconsole" -> "Metasploit Framework Console (AndroNix Edition)\nLoaded 2420 exploits, 1240 auxiliary modules.\nmsf6 > "
            cmd.startsWith("nmap") -> "Starting Nmap 7.94 ( https://nmap.org )\nNmap scan report for localhost (127.0.0.1)\nPORT 21/tcp open ftp\nPORT 22/tcp open ssh\nPORT 80/tcp open http\nNmap done: 1 IP address scanned."
            cmd.startsWith("python3") || cmd.startsWith("python") -> "Python 3.12.4 JIT Engine active.\n>>> print('AndroNix Python JIT Sandbox ready!')\nAndroNix Python JIT Sandbox ready!\n>>> "
            cmd == "help" -> "AndroNix Commands: ls, pwd, whoami, uname -a, msfconsole, nmap, python3, clear"
            else -> "zsh: command not found: $cmd"
        }
        history.add(LinuxTerminalLine("┌──(kali㉿flashmind)-[~]\n└─# $cmd", out, isError = out.startsWith("zsh:")))
        commandInput = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F141D)),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 1. AndroNix Top Navigation & Status Bar
        Surface(
            color = Color(0xFF1E2430),
            border = BorderStroke(1.dp, Color(0xFF2C3444)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        Surface(
                            color = Color(0xFF2A3242),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.clickable { showAppMenuDropdown = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF00FF66), modifier = Modifier.size(14.dp))
                                Text("AndroNix Menu", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        DropdownMenu(
                            expanded = showAppMenuDropdown,
                            onDismissRequest = { showAppMenuDropdown = false },
                            modifier = Modifier.background(Color(0xFF181F2C))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Kali XFCE Desktop", fontFamily = FontFamily.Monospace, color = Color.White) },
                                onClick = { showAppMenuDropdown = false; activeModule = "desktop" }
                            )
                            DropdownMenuItem(
                                text = { Text("Distro Installer Hub", fontFamily = FontFamily.Monospace, color = Color.White) },
                                onClick = { showAppMenuDropdown = false; activeModule = "installer" }
                            )
                            DropdownMenuItem(
                                text = { Text("Zsh Terminal CLI", fontFamily = FontFamily.Monospace, color = Color.White) },
                                onClick = { showAppMenuDropdown = false; activeModule = "terminal" }
                            )
                            DropdownMenuItem(
                                text = { Text("VNC Viewer Settings", fontFamily = FontFamily.Monospace, color = Color.White) },
                                onClick = { showAppMenuDropdown = false; activeModule = "vnc" }
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = activeModule == "desktop",
                        onClick = { activeModule = "desktop" },
                        label = { Text("Desktop", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF00FF66).copy(alpha = 0.2f), selectedLabelColor = Color(0xFF00FF66))
                    )
                    FilterChip(
                        selected = activeModule == "installer",
                        onClick = { activeModule = "installer" },
                        label = { Text("Distros", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF00FF66).copy(alpha = 0.2f), selectedLabelColor = Color(0xFF00FF66))
                    )
                    FilterChip(
                        selected = activeModule == "terminal",
                        onClick = { activeModule = "terminal" },
                        label = { Text("Terminal", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF00FF66).copy(alpha = 0.2f), selectedLabelColor = Color(0xFF00FF66))
                    )
                }
            }
        }

        // 2. Main Content Area (Desktop, Installer, Terminal, or VNC)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF05070A))
                .padding(10.dp)
        ) {
            when (activeModule) {
                "installer" -> {
                    // AndroNix Distro & DE Installer Hub
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color(0xFF131A26),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF222E42)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "AndroNix Linux Distro Installer & PRoot Engine",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                    color = Color(0xFF00FF66)
                                )
                                Text(
                                    text = "Install and run full Linux distributions with XFCE/LXDE desktop environments natively on your device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(distros.size) { index ->
                                val distro = distros[index]
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101622)),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (distro.isInstalled) Color(0xFF00FF66).copy(alpha = 0.5f) else Color(0xFF222E42)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = distro.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${distro.size} • ${distro.description}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondaryDark
                                            )
                                        }
                                        if (distro.isInstalled) {
                                            Button(
                                                onClick = {
                                                    activeModule = "desktop"
                                                    onShowMessage("Booted ${distro.name} successfully!")
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF66)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Launch", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    val updated = distros[index].copy(isInstalled = true)
                                                    distros[index] = updated
                                                    onShowMessage("${distro.name} installed successfully!")
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFF00FF66))
                                            ) {
                                                Text("Install", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color(0xFF00FF66))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "vnc" -> {
                    // VNC Viewer Settings & Connection Manager
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color(0xFF131A26),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF222E42)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "AndroNix VNC Client Configuration",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                    color = Color(0xFF00FF66)
                                )
                                Text(
                                    text = "Connection: localhost:5901\nColor Depth: 24-bit TrueColor\nDesktop Environment: XFCE 4.18\nAudio Support: PulseAudio Bridge Enabled",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = { activeModule = "desktop"; onShowMessage("Connected to VNC Server successfully!") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF66)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Connect VNC Display", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                "terminal" -> {
                    // Fullscreen Terminal View
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color(0xFF080C14),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF00FF66).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            LazyColumn(
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(history) { _, line ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = line.prompt,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                                            color = Color(0xFF00FF66),
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (line.output.isNotBlank()) {
                                            Text(
                                                text = line.output,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                                color = if (line.isError) Color(0xFFFF6B6B) else Color(0xFFE2E8F0)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = commandInput,
                                onValueChange = { commandInput = it },
                                placeholder = { Text("kali@flashmind:~#", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                colors = AyzenixDefaults.cyberTextFieldColors(),
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { executeCommand(commandInput) }),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("linux_terminal_input")
                            )
                            Button(
                                onClick = { executeCommand(commandInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF66)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("linux_terminal_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Run", tint = Color.Black, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                else -> {
                    // Kali XFCE Desktop GUI with File Icons & Watermark
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Watermark Logo
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ANDRONIX.",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 4.sp
                                ),
                                color = Color(0xFFFF9900).copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kali Linux Sovereign Edition",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextSecondaryDark
                            )
                        }

                        // Terminal Window Overlay
                        if (showTerminalWindow) {
                            Surface(
                                color = Color(0xFF0D121B),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF00FF66).copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(if (terminalFullscreen) 0.dp else 10.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF161F30), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color(0xFF00FF66), modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "kali@flashmind: ~ (Zsh)",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(onClick = { showTerminalWindow = false }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Minimize", tint = TextSecondaryDark, modifier = Modifier.size(14.dp))
                                            }
                                            IconButton(onClick = { terminalFullscreen = !terminalFullscreen }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Rounded.Fullscreen, contentDescription = "Maximize", tint = TextSecondaryDark, modifier = Modifier.size(14.dp))
                                            }
                                            IconButton(onClick = { showTerminalWindow = false }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFFF6B6B), modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }

                                    Surface(
                                        color = Color(0xFF080C14),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) {
                                        LazyColumn(
                                            contentPadding = PaddingValues(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            itemsIndexed(history) { _, line ->
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = line.prompt,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                                                        color = Color(0xFF00FF66),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (line.output.isNotBlank()) {
                                                        Text(
                                                            text = line.output,
                                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                                            color = if (line.isError) Color(0xFFFF6B6B) else Color(0xFFE2E8F0)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = commandInput,
                                            onValueChange = { commandInput = it },
                                            placeholder = { Text("kali@flashmind:~#", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                            colors = AyzenixDefaults.cyberTextFieldColors(),
                                            shape = RoundedCornerShape(8.dp),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { executeCommand(commandInput) }),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("linux_terminal_input")
                                        )
                                        Button(
                                            onClick = { executeCommand(commandInput) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF66)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .height(50.dp)
                                                .testTag("linux_terminal_send_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Run", tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Floating Bottom Control Toolbar & App Dock
        Surface(
            color = Color(0xFF141924),
            border = BorderStroke(1.dp, Color(0xFF232C3D)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Control Pill
                Surface(
                    color = Color(0xFF1B2230),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color(0xFF2E3A50)),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp).clickable { showAppMenuDropdown = true })
                        Text("•", color = TextSecondaryDark)
                        Text("Esc", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp, modifier = Modifier.clickable { executeCommand("clear") })
                        Text("Tab", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp, modifier = Modifier.clickable { executeCommand("help") })
                        Text("•", color = TextSecondaryDark)
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Maximize", tint = Color.White, modifier = Modifier.size(18.dp).clickable { terminalFullscreen = !terminalFullscreen })
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power", tint = Color(0xFFFF6B6B), modifier = Modifier.size(18.dp).clickable { history.clear(); showTerminalWindow = false })
                        Icon(Icons.Rounded.Remove, contentDescription = "Minimize", tint = Color.White, modifier = Modifier.size(18.dp).clickable { showTerminalWindow = !showTerminalWindow })
                    }
                }

                // Bottom App Dock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF1A2230),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF2D3950))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { activeModule = "desktop"; showTerminalWindow = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Terminal, contentDescription = "Terminal", tint = Color(0xFF00FF66), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { activeModule = "installer" }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Download, contentDescription = "Distros", tint = Color(0xFF00FF66), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { activeModule = "vnc" }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Settings, contentDescription = "VNC", tint = Color(0xFF00FF66), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { activeModule = "terminal" }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Code, contentDescription = "CLI", tint = Color(0xFF00FF66), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { history.clear() }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = TextSecondaryDark, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}




