#  Report Downloader

Automated system for downloading  reports from RSS news feeds.

## Features
✅ **RSS Feed Parsing** - Extracts news items from RSS feeds  
✅ **Smart Download Detection** - Downloads news pages as HTML  
✅ **HTML to PDF Conversion** - Automatically converts HTML to PDF (configurable)  
✅ **Rate Limiting** - Configurable delay between downloads (default: 2 seconds)  
✅ **Organized Storage** - Files saved to `{base-path}/{issuer-name}/{filename}`  
✅ **State Tracking** - H2 database prevents duplicate downloads  
✅ **File Validation** - Size limits and extension filtering  

## Quick Start

### Build
```bash
./mvnw clean package
```

### Run Tests
```bash
./mvnw test
```

## How It Works

1. **Fetch RSS Feed** - Downloads and parses RSS feed from configured URL
2. **Filter Processed** - Checks database to skip already-downloaded items
3. **Extract Links** - Parses each news page HTML to find download URLs
4. **Download Files** - Downloads with rate limiting and retry logic
5. **Convert HTML to PDF** - (If enabled) Converts downloaded HTML to PDF
6. **Organize** - Saves to folder structure: `{issuer}/{filename}`
7. **Track State** - Records status in H2 database

