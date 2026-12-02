/*
 * Copyright 2026 Arif Banai (arif-banai)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.jagrosh.jmusicbot.listener.interaction;

import com.jagrosh.jmusicbot.audio.AudioHandler;
import com.jagrosh.jmusicbot.service.MusicService;
import net.dv8tion.jda.api.exceptions.ErrorHandler;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditData;

import java.util.function.Consumer;

/**
 * Factory methods for MusicService.OutputAdapter used by interaction listeners.
 */
public final class OutputAdapters {

    private OutputAdapters() {
    }

    /**
     * Edits the message a component belongs to with plain text. A Components V2 widget cannot
     * take message content, so its text goes into a text display instead.
     */
    private static net.dv8tion.jda.api.requests.restaction.interactions.MessageEditCallbackAction editText(
            net.dv8tion.jda.api.interactions.components.ComponentInteraction event, String content) {
        net.dv8tion.jda.api.entities.Message message = event.getMessage();
        return message != null && message.isUsingComponentsV2()
                ? event.editMessage(com.jagrosh.jmusicbot.utils.ComponentsV2.text(content))
                : event.editMessage(content);
    }
    /**
     * Adapter for playback control buttons: replies and edits now-playing message.
     */
    public static MusicService.OutputAdapter forPlaybackButton(net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            @Override
            public void replySuccess(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyError(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyWarning(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void editMessage(String content) {
                editText(event, content).queue();
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
                editText(event, content).queue(hook -> hook.retrieveOriginal().queue(onSuccess));
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
                editCard(event, asEditData(handler.getNowPlaying(event.getJDA())));
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
                editCard(event, asEditData(handler.getNoMusicPlaying(event.getJDA())));
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    /**
     * Adapter for favorite playback button:
     * success replies are public, warnings/errors remain ephemeral.
     */
    public static MusicService.OutputAdapter forFavoritePlaybackButton(net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            private void sendResponse(String content, boolean ephemeral) {
                if (!event.isAcknowledged()) {
                    var reply = event.reply(content);
                    if (ephemeral) {
                        reply.setEphemeral(true);
                    }
                    reply.queue();
                    return;
                }

                var followup = event.getHook().sendMessage(content);
                if (ephemeral) {
                    followup.setEphemeral(true);
                }
                followup.queue();
            }

            @Override
            public void replySuccess(String content) {
                sendResponse(content, false);
            }

            @Override
            public void replyError(String content) {
                sendResponse(content, true);
            }

            @Override
            public void replyWarning(String content) {
                sendResponse(content, true);
            }

            @Override
            public void editMessage(String content) {
                editText(event, content).queue();
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
                editText(event, content).queue(hook -> hook.retrieveOriginal().queue(onSuccess));
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
                editCard(event, asEditData(handler.getNowPlaying(event.getJDA())));
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
                editCard(event, asEditData(handler.getNoMusicPlaying(event.getJDA())));
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    /**
     * Edits the message the button belongs to. Once the interaction has been answered (the
     * favorite button replies "Downloading..." first), {@code event.editMessage} is no longer
     * allowed, and the hook's original is the reply, so the card is edited directly.
     */
    static void editCard(net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent event,
                         MessageEditData data) {
        if (event.isAcknowledged()) {
            // A slow action (a download) can finish after the card was replaced or deleted.
            event.getMessage().editMessage(data).queue(null, new ErrorHandler().ignore(ErrorResponse.UNKNOWN_MESSAGE));
        } else {
            event.editMessage(data).queue();
        }
    }

    /**
     * Adapter for queue embed actions: only errors/warnings are replied; success updates the embed instead.
     */
    public static MusicService.OutputAdapter forQueueEmbed(net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            @Override
            public void replySuccess(String content) {
            }

            @Override
            public void replyError(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyWarning(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void editMessage(String content) {
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    /**
     * Adapter for history embed actions: all feedback via ephemeral reply.
     */
    public static MusicService.OutputAdapter forHistoryReply(net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            @Override
            public void replySuccess(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyError(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyWarning(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void editMessage(String content) {
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    /**
     * Adapter for playlists embed actions: all feedback via ephemeral reply.
     */
    public static MusicService.OutputAdapter forPlaylistsReply(net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            @Override
            public void replySuccess(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyError(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyWarning(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void editMessage(String content) {
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    /**
     * Adapter for queue move select: only errors/warnings replied.
     */
    public static MusicService.OutputAdapter forQueueMoveSelect(net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            @Override
            public void replySuccess(String content) {
            }

            @Override
            public void replyError(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyWarning(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void editMessage(String content) {
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    /**
     * Adapter for history save modal: all feedback via ephemeral reply.
     */
    public static MusicService.OutputAdapter forHistoryModal(net.dv8tion.jda.api.events.interaction.ModalInteractionEvent event) {
        return new MusicService.OutputAdapter() {
            @Override
            public void replySuccess(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyError(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void replyWarning(String content) {
                event.reply(content).setEphemeral(true).queue();
            }

            @Override
            public void editMessage(String content) {
            }

            @Override
            public void editMessage(String content, Consumer<net.dv8tion.jda.api.entities.Message> onSuccess) {
            }

            @Override
            public void editNowPlaying(AudioHandler handler) {
            }

            @Override
            public void editNoMusic(AudioHandler handler) {
            }

            @Override
            public void onShowHelp() {
            }
        };
    }

    private static MessageEditData asEditData(MessageCreateData source) {
        return com.jagrosh.jmusicbot.utils.ComponentsV2.editOf(source);
    }
}
