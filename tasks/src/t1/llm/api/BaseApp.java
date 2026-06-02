package t1.llm.api;


import commons.model.Conversation;
import commons.model.Message;
import commons.model.Role;

import java.util.Scanner;

/**
 * Interactive chat loop shared by all provider App classes.
 * <p>
 * Reads user input from stdin, maintains conversation history, calls the chosen client,
 * and loops until the user types "exit".
 */
public class BaseApp {

    public static void start(boolean stream, AiClient client) {
        String exitCommand = "exit";

        var chatHistory = new Conversation();
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Ask anything or type " + exitCommand + " to quit");
            while (true) {
                System.out.print("=> ");
                String userInput = scanner.nextLine().strip();

                if (userInput.equalsIgnoreCase(exitCommand)) {
                    System.out.println("Goodbye!");
                    break;
                }

                Message message = new Message(Role.USER, userInput);
                chatHistory.addMessage(message);

                System.out.print("Assistant: ");

                Message response = stream
                        ? client.streamResponse(chatHistory.getMessages())
                        : client.response(chatHistory.getMessages());

                chatHistory.addMessage(response);
            }
        }
    }
}
