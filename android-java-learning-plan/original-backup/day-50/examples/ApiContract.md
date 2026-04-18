# Day 50 API Contract Skeleton

## Base URL
`https://api.example.com/v1/`

## Common Response Envelope
```json
{
  "code": 0,
  "message": "ok",
  "data": { ... },
  "pagination": {
    "next_cursor": "string | null",
    "has_more": true
  }
}
```

## Error Codes
| Code | Meaning |
|------|---------|
| 0 | Success |
| 1001 | Invalid parameter |
| 1002 | Resource not found |
| 2001 | Network timeout (client synthetic) |
| 5000 | Server internal error |

## Endpoints

### GET /feed
**Parameters**
- `cursor` (string, optional): pagination cursor
- `category` (string, optional): content category
- `limit` (int, default 20): page size

**Response `data`**
```json
{
  "items": [
    {
      "item_id": "vid_001",
      "title": "Android Performance Tips",
      "cover_url": "https://cdn.example.com/001.jpg",
      "category": "tech",
      "published_at": 1713200000,
      "is_favorite": false
    }
  ]
}
```

### GET /search
**Parameters**
- `q` (string, required): search keyword
- `cursor` (string, optional): pagination cursor

### POST /collections
**Request Body**
```json
{
  "item_id": "vid_001",
  "action": "add"
}
```

**Response `data`**
```json
{
  "item_id": "vid_001",
  "is_favorite": true
}
```
