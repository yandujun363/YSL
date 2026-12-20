// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;

/** Small file helpers shared by config, account storage and gacha storage. */
public final class FileOps
{
    private static final Set<PosixFilePermission> OWNER_FILE = EnumSet.of(
        PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
    private static final Set<PosixFilePermission> OWNER_DIR = EnumSet.of(
        PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE);

    private FileOps()
    {
    }

    public static String readString(Path file) throws IOException
    {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    public static void writeStringAtomic(Path target, String content, boolean ownerOnly) throws IOException
    {
        writeBytesAtomic(target, content.getBytes(StandardCharsets.UTF_8), ownerOnly);
    }

    public static void writeBytesAtomic(Path target, byte[] content, boolean ownerOnly) throws IOException
    {
        Path parent = target.toAbsolutePath().getParent();
        if (parent != null)
        {
            Files.createDirectories(parent);
        }

        Path temp = Files.createTempFile(parent, target.getFileName().toString(), ".tmp");
        boolean moved = false;
        try
        {
            Files.write(temp, content);
            if (ownerOnly)
            {
                restrictFile(temp);
            }

            try
            {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            catch (AtomicMoveNotSupportedException ignored)
            {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }

            moved = true;
        }
        finally
        {
            if (!moved)
            {
                try
                {
                    Files.deleteIfExists(temp);
                }
                catch (IOException ignored)
                {
                    // Nothing more we can do here.
                }
            }
        }
    }

    public static void restrictFile(Path file)
    {
        try
        {
            Files.setPosixFilePermissions(file, OWNER_FILE);
        }
        catch (UnsupportedOperationException | IOException ignored)
        {
            // Windows and some file systems do not support POSIX permissions.
        }
    }

    public static void restrictDirectory(Path directory)
    {
        try
        {
            Files.setPosixFilePermissions(directory, OWNER_DIR);
        }
        catch (UnsupportedOperationException | IOException ignored)
        {
            // Best effort only.
        }
    }
}

