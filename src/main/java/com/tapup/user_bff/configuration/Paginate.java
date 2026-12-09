package com.tapup.user_bff.configuration;

public class Paginate {
    private boolean first;
    private boolean last;
    private int page;
    private int totalPages;
    private int totalElements;
    private int size;

    public static PaginateBuilder builder() {
        return new PaginateBuilder();
    }

    public boolean isFirst() {
        return this.first;
    }

    public boolean isLast() {
        return this.last;
    }

    public int getPage() {
        return this.page;
    }

    public int getTotalPages() {
        return this.totalPages;
    }

    public int getTotalElements() {
        return this.totalElements;
    }

    public int getSize() {
        return this.size;
    }

    public void setFirst(final boolean first) {
        this.first = first;
    }

    public void setLast(final boolean last) {
        this.last = last;
    }

    public void setPage(final int page) {
        this.page = page;
    }

    public void setTotalPages(final int totalPages) {
        this.totalPages = totalPages;
    }

    public void setTotalElements(final int totalElements) {
        this.totalElements = totalElements;
    }

    public void setSize(final int size) {
        this.size = size;
    }

    public boolean equals(final Object o) {
        if (o == this) {
            return true;
        } else if (!(o instanceof Paginate)) {
            return false;
        } else {
            Paginate other = (Paginate)o;
            if (!other.canEqual(this)) {
                return false;
            } else if (this.isFirst() != other.isFirst()) {
                return false;
            } else if (this.isLast() != other.isLast()) {
                return false;
            } else if (this.getPage() != other.getPage()) {
                return false;
            } else if (this.getTotalPages() != other.getTotalPages()) {
                return false;
            } else if (this.getTotalElements() != other.getTotalElements()) {
                return false;
            } else {
                return this.getSize() == other.getSize();
            }
        }
    }

    protected boolean canEqual(final Object other) {
        return other instanceof Paginate;
    }

    public int hashCode() {
        boolean PRIME = true;
        int result = 1;
        result = result * 59 + (this.isFirst() ? 79 : 97);
        result = result * 59 + (this.isLast() ? 79 : 97);
        result = result * 59 + this.getPage();
        result = result * 59 + this.getTotalPages();
        result = result * 59 + this.getTotalElements();
        result = result * 59 + this.getSize();
        return result;
    }

    public String toString() {
        return "Paginate(first=" + this.isFirst() + ", last=" + this.isLast() + ", page=" + this.getPage() + ", totalPages=" + this.getTotalPages() + ", totalElements=" + this.getTotalElements() + ", size=" + this.getSize() + ")";
    }

    public Paginate() {
    }

    public Paginate(final boolean first, final boolean last, final int page, final int totalPages, final int totalElements, final int size) {
        this.first = first;
        this.last = last;
        this.page = page;
        this.totalPages = totalPages;
        this.totalElements = totalElements;
        this.size = size;
    }

    public static class PaginateBuilder {
        private boolean first;
        private boolean last;
        private int page;
        private int totalPages;
        private int totalElements;
        private int size;

        PaginateBuilder() {
        }

        public PaginateBuilder first(final boolean first) {
            this.first = first;
            return this;
        }

        public PaginateBuilder last(final boolean last) {
            this.last = last;
            return this;
        }

        public PaginateBuilder page(final int page) {
            this.page = page;
            return this;
        }

        public PaginateBuilder totalPages(final int totalPages) {
            this.totalPages = totalPages;
            return this;
        }

        public PaginateBuilder totalElements(final int totalElements) {
            this.totalElements = totalElements;
            return this;
        }

        public PaginateBuilder size(final int size) {
            this.size = size;
            return this;
        }

        public Paginate build() {
            return new Paginate(this.first, this.last, this.page, this.totalPages, this.totalElements, this.size);
        }

        public String toString() {
            return "Paginate.PaginateBuilder(first=" + this.first + ", last=" + this.last + ", page=" + this.page + ", totalPages=" + this.totalPages + ", totalElements=" + this.totalElements + ", size=" + this.size + ")";
        }
    }
}