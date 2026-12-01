package edu.persianlearningapp.shared.DTO;

import java.util.ArrayList;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public class UC10ChapterReadingDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final UC1ChapterDTO chapter;
    private final List<Section> sections;
    private final List<UC4GlossaryEntryDTO> glossaryEntries;
    public UC10ChapterReadingDTO(UC1ChapterDTO chapter, List<Section> sections,
            List<UC4GlossaryEntryDTO> glossaryEntries) {
        this.chapter = chapter;
        this.sections = Collections.unmodifiableList(new ArrayList<>(sections));
        this.glossaryEntries = Collections.unmodifiableList(new ArrayList<>(glossaryEntries));
    }
    public UC1ChapterDTO getChapter() {
        return chapter;
    }
    public List<Section> getSections() {
        return sections;
    }
    public List<UC4GlossaryEntryDTO> getGlossaryEntries() {
        return glossaryEntries;
    }
    public static class Section implements Serializable {

        private static final long serialVersionUID = 1L;
        private final UC2ChapterComponentDTO component;
        private final UC3ComponentContentDTO content;
        public Section(UC2ChapterComponentDTO component, UC3ComponentContentDTO content) {
            this.component = component;
            this.content = content;
        }
        public UC2ChapterComponentDTO getComponent() {
            return component;
        }
        public UC3ComponentContentDTO getContent() {
            return content;
        }
    }
}